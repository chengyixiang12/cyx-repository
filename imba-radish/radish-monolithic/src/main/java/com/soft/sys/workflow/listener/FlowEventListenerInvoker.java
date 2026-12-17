package com.soft.sys.workflow.listener;

import com.soft.common.exception.GlobalException;
import com.soft.common.workflow.listener.FlowEventContext;
import com.soft.common.workflow.listener.FlowEventType;
import com.soft.common.workflow.listener.FlowListener;
import com.soft.common.workflow.model.FlowDefinition;
import com.soft.common.workflow.model.FlowEdge;
import com.soft.common.workflow.model.FlowListenerDef;
import com.soft.common.workflow.model.FlowNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 流程监听器调度器：把 DSL 里的 {@link FlowListenerDef} 解析成 Spring Bean 的方法调用。
 *
 * <h3>调用约定</h3>
 * <ul>
 *   <li>Bean 实现了 {@link FlowListener} 且未配置 method：调用 {@code onEvent(FlowEventContext)}；</li>
 *   <li>配置了 method：优先匹配 {@code method(FlowEventContext)}，其次匹配空参 {@code method()}；</li>
 *   <li>方法必须 public，可以是 CGLIB 代理后的方法（按运行时类型查找，@Transactional 等代理正常工作）。</li>
 * </ul>
 *
 * <h3>异常策略</h3>
 * <p>{@code ignoreError} 默认 true：监听器异常只记 ERROR 日志，不阻断审批；
 * 置为 false 时异常直接抛出，由办理事务回滚。业务关键动作（如下游建单）建议置 false。</p>
 *
 * <h3>事务可见性</h3>
 * <p>监听器与流程推进在同一事务、同一线程内同步执行。此刻 wf_task / wf_instance 的最新状态
 * 可能还没落库，所以上下文里已经带上了节点名与办理人；确实需要读库的场景请监听
 * {@code node_leave}，或在自己的 Bean 里发 Spring Event 并用 {@code @TransactionalEventListener}
 * 延到提交后执行。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FlowEventListenerInvoker {

    private final ApplicationContext applicationContext;

    /** bean#method -> 可调用句柄；Bean 的方法是固定不变的，缓存一次即可 */
    private final Map<String, Handler> handlers = new ConcurrentHashMap<>();

    /**
     * 触发监听。
     *
     * @param event        本次事件类型
     * @param defs         节点或连线上的监听配置
     * @param defaultEvent 配置未写 event 时采用的默认事件
     * @param context      上下文
     */
    public void fire(FlowEventType event, List<FlowListenerDef> defs, String defaultEvent, FlowEventContext context) {
        if (defs == null || defs.isEmpty() || event == null) {
            return;
        }
        for (FlowListenerDef def : defs) {
            if (def == null || StringUtils.isBlank(def.getBean())) {
                continue;
            }
            String declared = StringUtils.defaultIfBlank(def.getEvent(), defaultEvent);
            if (!event.getCode().equalsIgnoreCase(declared)) {
                continue;
            }
            invoke(def, context);
        }
    }

    /**
     * 发布前校验：Bean 是否存在、方法是否可调用。宁可发布时挡住，也别等到线上办理才报错。
     */
    public void validate(FlowDefinition definition) {
        if (definition == null) {
            return;
        }
        List<String> problems = new ArrayList<>();
        if (definition.getNodes() != null) {
            for (FlowNode node : definition.getNodes()) {
                check(node.getListeners(), "节点「" + node.getName() + "」", problems);
            }
        }
        if (definition.getEdges() != null) {
            for (FlowEdge edge : definition.getEdges()) {
                check(edge.getListeners(), "连线「" + edge.getFrom() + " → " + edge.getTo() + "」", problems);
            }
        }
        if (!problems.isEmpty()) {
            throw new GlobalException("流程监听器配置有误：" + String.join("；", problems));
        }
    }

    /**
     * 可供设计器选择的监听器 Bean（实现 {@link FlowListener} 的那些）
     */
    public List<ListenerBean> available() {
        return applicationContext.getBeansOfType(FlowListener.class).entrySet().stream()
                .map(entry -> new ListenerBean(entry.getKey(), entry.getValue().description()))
                .sorted(Comparator.comparing(ListenerBean::name))
                .toList();
    }

    /**
     * 设计器下拉用的监听器描述
     *
     * @param name        Spring Bean 名（DSL 里配的就是它）
     * @param description 监听器自述用途
     */
    public record ListenerBean(String name, String description) {
    }

    private void check(List<FlowListenerDef> defs, String where, List<String> problems) {
        if (defs == null) {
            return;
        }
        for (FlowListenerDef def : defs) {
            if (def == null || StringUtils.isBlank(def.getBean())) {
                problems.add(where + "存在未填写 Bean 名的监听器");
                continue;
            }
            if (def.getEvent() != null && FlowEventType.of(def.getEvent()) == null) {
                problems.add(where + "监听事件不支持：" + def.getEvent());
                continue;
            }
            try {
                Object bean = applicationContext.getBean(def.getBean().trim());
                handler(bean, def);
            } catch (Exception e) {
                problems.add(where + "监听器「" + def.getBean() + "」不可用：" + e.getMessage());
            }
        }
    }

    private void invoke(FlowListenerDef def, FlowEventContext context) {
        String beanName = def.getBean().trim();
        try {
            Object bean = applicationContext.getBean(beanName);
            handler(bean, def).invoke(context);
        } catch (Throwable e) {
            Throwable cause = e instanceof InvocationTargetException ite && ite.getTargetException() != null
                    ? ite.getTargetException()
                    : e;
            if (Boolean.FALSE.equals(def.getIgnoreError())) {
                throw cause instanceof RuntimeException runtimeException
                        ? runtimeException
                        : new GlobalException("流程监听器执行失败：" + beanName + " - " + cause.getMessage(), cause);
            }
            log.error("流程监听器执行失败已跳过：event={} bean={} method={} instance={} node={}",
                    context.getEvent(), beanName, def.getMethod(), context.getInstanceId(),
                    context.getNodeName(), cause);
        }
    }

    private Handler handler(Object bean, FlowListenerDef def) {
        String methodName = StringUtils.trimToNull(def.getMethod());
        String key = bean.getClass().getName() + "#" + (methodName == null ? "onEvent" : methodName);
        return handlers.computeIfAbsent(key, k -> resolve(bean, def, methodName));
    }

    private Handler resolve(Object bean, FlowListenerDef def, String methodName) {
        // 未指定方法且实现了接口：直接走接口，避免再反射找一遍
        if (methodName == null && bean instanceof FlowListener listener) {
            return listener::onEvent;
        }
        String target = methodName == null ? "onEvent" : methodName;
        Method[] methods = bean.getClass().getMethods();

        Method withContext = null;
        Method noArgs = null;
        for (Method method : methods) {
            if (!method.getName().equals(target)) {
                continue;
            }
            Class<?>[] params = method.getParameterTypes();
            if (params.length == 1 && params[0].isAssignableFrom(FlowEventContext.class) && withContext == null) {
                withContext = method;
            } else if (params.length == 0 && noArgs == null) {
                noArgs = method;
            }
        }
        if (withContext != null) {
            Method target1 = withContext;
            return ctx -> invokeQuietly(target1, bean, ctx);
        }
        if (noArgs != null) {
            Method target2 = noArgs;
            return ctx -> invokeQuietly(target2, bean);
        }
        throw new IllegalStateException("Bean「" + def.getBean() + "」没有可用的监听方法："
                + target + "(FlowEventContext) 或 " + target + "()");
    }

    private Object invokeQuietly(Method method, Object bean, Object... args) throws Throwable {
        try {
            if (!method.canAccess(bean)) {
                method.setAccessible(true);
            }
        } catch (RuntimeException ignored) {
            // 模块化环境下可能拒绝开放访问，交给 invoke 抛出的真实异常
        }
        try {
            return method.invoke(bean, args);
        } catch (InvocationTargetException e) {
            throw e.getTargetException() == null ? e : e.getTargetException();
        }
    }

    /** 已解析好的方法调用句柄 */
    @FunctionalInterface
    private interface Handler {
        void invoke(FlowEventContext context) throws Throwable;
    }
}
