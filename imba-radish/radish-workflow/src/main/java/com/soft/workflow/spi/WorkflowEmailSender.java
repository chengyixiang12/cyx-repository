package com.soft.workflow.spi;

/**
 * 工作流邮件发送契约（依赖倒置 SPI）。
 *
 * <p>工作流模块不直接依赖宿主服务的邮件事件发布器，由宿主提供实现
 * （如 system 的 {@code SystemWorkflowEmailSender} 委托 {@code EmailPublisher}）。</p>
 *
 * @author cyx
 */
public interface WorkflowEmailSender {

    /**
     * 发送 HTML 邮件
     */
    void sendEmail(String to, String subject, String content);
}
