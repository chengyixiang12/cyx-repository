package com.soft.common.workflow.listener;

/**
 * 流程监听器契约。
 *
 * <p>实现类注册为 Spring Bean 后，在流程设计器的节点/连线属性里按 Bean 名引用即可。
 * 一个 Bean 可以被多个节点复用，具体是哪个节点触发，从 {@link FlowEventContext} 里取。
 *
 * <pre>{@code
 * @Component
 * public class OrderPaidListener implements FlowListener {
 *     @Override
 *     public void onEvent(FlowEventContext ctx) {
 *         if ("paid".equals(ctx.getBusinessKey())) { ... }
 *     }
 *     @Override
 *     public String description() {
 *         return "订单支付后同步财务凭证";
 *     }
 * }
 * }</pre>
 *
 * <p>不实现本接口的普通 Bean 也支持，只要配置方法名，方法签名可以是
 * {@code (FlowEventContext)} 或空参。</p>
 */
public interface FlowListener {

    /**
     * 事件回调。运行在流程办理事务内，抛异常是否回滚由配置项「异常不阻断流程」决定。
     */
    void onEvent(FlowEventContext context);

    /**
     * 设计器下拉里展示的说明，默认取类名
     */
    default String description() {
        return getClass().getSimpleName();
    }
}
