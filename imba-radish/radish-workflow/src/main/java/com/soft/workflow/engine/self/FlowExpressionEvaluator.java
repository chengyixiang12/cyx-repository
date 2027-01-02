package com.soft.workflow.engine.self;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 流程条件表达式求值器。
 *
 * <p>安全约束：不使用任何脚本引擎（Groovy/JEXL/SpEL），只解析「变量 比较符 字面量」这一种
 * 最小语法，并用 || / &amp;&amp; 做组合。操作数只能是变量快照里的键或字面量，无法访问对象方法、
 * 无法调用系统 API，杜绝条件表达式变成代码注入入口。</p>
 *
 * <p>支持语法：{@code amount > 5000}、{@code dept == "技术部"}、{@code level <= 3 &amp;&amp; amount >= 100}。
 * 表达式为空视为 true（默认分支）。</p>
 */
@Slf4j
@Component
public class FlowExpressionEvaluator {

    private static final Pattern COMPARE = Pattern.compile(
            "^\\s*([\\w.]+)\\s*(>=|<=|==|!=|>|<)\\s*(.+?)\\s*$");

    /**
     * 求值；空表达式返回 true，解析失败保守返回 false 并记录告警。
     */
    public boolean evaluate(String expression, Map<String, Object> variables) {
        if (expression == null || expression.isBlank()) {
            return true;
        }
        try {
            return evalOr(expression, variables);
        } catch (Exception e) {
            log.warn("条件表达式求值失败，按不匹配处理：{} -> {}", expression, e.getMessage());
            return false;
        }
    }

    private boolean evalOr(String expr, Map<String, Object> variables) {
        for (String part : splitTopLevel(expr, "||")) {
            if (evalAnd(part, variables)) {
                return true;
            }
        }
        return false;
    }

    private boolean evalAnd(String expr, Map<String, Object> variables) {
        for (String part : splitTopLevel(expr, "&&")) {
            if (!evalCompare(part, variables)) {
                return false;
            }
        }
        return true;
    }

    private boolean evalCompare(String expr, Map<String, Object> variables) {
        String normalized = expr.trim();
        // 支持 !(...)、(...) 包裹
        if (normalized.startsWith("!(") && normalized.endsWith(")")) {
            return !evalOr(normalized.substring(2, normalized.length() - 1), variables);
        }
        if (normalized.startsWith("(") && normalized.endsWith(")")) {
            return evalOr(normalized.substring(1, normalized.length() - 1), variables);
        }
        Matcher matcher = COMPARE.matcher(normalized);
        if (!matcher.matches()) {
            // 单值布尔变量，如 ${approved}
            Object value = variables.get(normalized);
            return Boolean.TRUE.equals(value);
        }
        String key = matcher.group(1);
        String op = matcher.group(2);
        String literal = matcher.group(3).trim();
        Object left = variables.get(key);
        return compare(left, op, literal);
    }

    private boolean compare(Object left, String op, String literal) {
        // 数字比较
        if (isNumericLiteral(literal)) {
            BigDecimal right = new BigDecimal(stripQuotes(literal));
            if (left == null) {
                return "!=".equals(op);
            }
            BigDecimal leftNum = toNumber(left);
            if (leftNum == null) {
                return "!=".equals(op);
            }
            int cmp = leftNum.compareTo(right);
            return switch (op) {
                case ">" -> cmp > 0;
                case ">=" -> cmp >= 0;
                case "<" -> cmp < 0;
                case "<=" -> cmp <= 0;
                case "==" -> cmp == 0;
                case "!=" -> cmp != 0;
                default -> false;
            };
        }
        // 字符串/布尔比较
        String right = stripQuotes(literal);
        String leftStr = left == null ? null : String.valueOf(left);
        boolean equal = right.equals(leftStr);
        return switch (op) {
            case "==" -> equal;
            case "!=" -> !equal;
            default -> false;
        };
    }

    /** 按顶层分隔符切分，忽略括号内的分隔符。 */
    private String[] splitTopLevel(String expr, String delimiter) {
        java.util.List<String> parts = new java.util.ArrayList<>();
        int depth = 0;
        int start = 0;
        for (int i = 0; i < expr.length(); i++) {
            char c = expr.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
            } else if (depth == 0 && expr.startsWith(delimiter, i)) {
                parts.add(expr.substring(start, i));
                i += delimiter.length() - 1;
                start = i + 1;
            }
        }
        parts.add(expr.substring(start));
        return parts.toArray(new String[0]);
    }

    private boolean isNumericLiteral(String literal) {
        String s = stripQuotes(literal);
        try {
            new BigDecimal(s);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private BigDecimal toNumber(Object value) {
        try {
            if (value instanceof Number n) {
                return new BigDecimal(n.toString());
            }
            return new BigDecimal(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String stripQuotes(String value) {
        String s = value.trim();
        if (s.length() >= 2 && ((s.startsWith("\"") && s.endsWith("\""))
                || (s.startsWith("'") && s.endsWith("'")))) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }
}
