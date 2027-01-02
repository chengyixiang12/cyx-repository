package com.soft.sys.workflow.provider;

import com.soft.sys.event.EmailPublisher;
import com.soft.workflow.spi.WorkflowEmailSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * system 对工作流邮件发送 SPI 的实现：委托 {@link EmailPublisher} 异步发送。
 *
 * @author cyx
 */
@Component
@RequiredArgsConstructor
public class SystemWorkflowEmailSender implements WorkflowEmailSender {

    private final EmailPublisher emailPublisher;

    @Override
    public void sendEmail(String to, String subject, String content) {
        emailPublisher.send(to, subject, content);
    }
}
