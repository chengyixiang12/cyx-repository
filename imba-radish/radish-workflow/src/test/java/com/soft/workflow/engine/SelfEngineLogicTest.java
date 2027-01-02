package com.soft.workflow.engine;

import com.alibaba.fastjson2.JSON;
import com.soft.workflow.engine.self.FlowExpressionEvaluator;
import com.soft.workflow.dsl.model.FlowDefinition;
import com.soft.workflow.dsl.model.FlowEdge;
import com.soft.workflow.dsl.model.FlowNode;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 自研引擎核心纯逻辑测试：条件表达式求值 + DSL 解析。
 *
 * <p>不依赖 Spring 容器，只验证决定流程走向的关键算法，防止分支选错。</p>
 */
class SelfEngineLogicTest {

    private final FlowExpressionEvaluator evaluator = new FlowExpressionEvaluator();

    @Test
    void numericComparison() {
        Map<String, Object> vars = new HashMap<>();
        vars.put("amount", 8000);
        assertTrue(evaluator.evaluate("amount > 5000", vars));
        assertFalse(evaluator.evaluate("amount <= 5000", vars));
        assertTrue(evaluator.evaluate("amount >= 8000", vars));
    }

    @Test
    void stringComparison() {
        Map<String, Object> vars = new HashMap<>();
        vars.put("dept", "技术部");
        assertTrue(evaluator.evaluate("dept == \"技术部\"", vars));
        assertFalse(evaluator.evaluate("dept != \"技术部\"", vars));
    }

    @Test
    void compoundAndOr() {
        Map<String, Object> vars = new HashMap<>();
        vars.put("amount", 8000);
        vars.put("level", 2);
        assertTrue(evaluator.evaluate("amount > 5000 && level <= 3", vars));
        assertFalse(evaluator.evaluate("amount > 9000 && level <= 3", vars));
        assertTrue(evaluator.evaluate("amount > 9000 || level <= 3", vars));
    }

    @Test
    void emptyConditionIsTrue() {
        assertTrue(evaluator.evaluate("", new HashMap<>()));
        assertTrue(evaluator.evaluate(null, new HashMap<>()));
    }

    @Test
    void malformedConditionIsFalse() {
        // 解析失败保守返回 false，不能误走分支
        assertFalse(evaluator.evaluate("amount ~~ nonsense", new HashMap<>()));
    }

    @Test
    void dslRoundTrip() {
        String json = """
                {
                  "code":"leave","name":"请假","version":1,
                  "nodes":[
                    {"id":"n1","type":"start","name":"开始","pos":{"x":80,"y":160},"config":{}},
                    {"id":"n2","type":"approval","name":"审批","pos":{"x":300,"y":160},"config":{"assignee":"deptLeader"}},
                    {"id":"n3","type":"end","name":"结束","pos":{"x":520,"y":160},"config":{}}
                  ],
                  "edges":[
                    {"id":"e1","from":"n1","to":"n2"},
                    {"id":"e2","from":"n2","to":"n3"}
                  ]
                }
                """;
        FlowDefinition dsl = JSON.parseObject(json, FlowDefinition.class);
        assertNotNull(dsl);
        assertEquals(3, dsl.getNodes().size());
        assertEquals(2, dsl.getEdges().size());
        assertNotNull(dsl.startNode());
        assertEquals("n1", dsl.startNode().getId());
        assertEquals("n2", dsl.node("n2").getId());
        assertEquals(FlowNode.TYPE_APPROVAL, dsl.node("n2").getType());
        FlowEdge first = dsl.getEdges().get(0);
        assertEquals("n1", first.getFrom());
    }
}
