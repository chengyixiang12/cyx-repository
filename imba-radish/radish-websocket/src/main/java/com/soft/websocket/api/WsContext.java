package com.soft.websocket.api;

import com.soft.common.constants.WebSocketConstant;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Map;

/**
 * WebSocket 连接上下文。
 *
 * <p>屏蔽底层 {@link WebSocketSession}，业务处理器只依赖本上下文对象。
 * 后续拆分为 WS 网关服务时，可替换为远程上下文实现，业务代码无需改动。</p>
 *
 * @author cyx
 */
public final class WsContext {

    private final WebSocketSession session;

    private WsContext(WebSocketSession session) {
        this.session = session;
    }

    public static WsContext of(WebSocketSession session) {
        return new WsContext(session);
    }

    /**
     * 过渡期使用：内核与业务 handler 尚未完全迁移时用于访问原始连接。
     * 网关化后应移除，只保留下面的语义化方法。
     */
    public WebSocketSession session() {
        return session;
    }

    public Map<String, Object> attributes() {
        return session.getAttributes();
    }

    public Object attribute(String key) {
        return session.getAttributes().get(key);
    }

    /**
     * 用户 ID 由握手拦截器写入，避免内核依赖业务 UserDTO
     */
    public Long userId() {
        Object value = attribute(WebSocketConstant.WS_USER_ID);
        return value instanceof Long id ? id : null;
    }

    public String deviceType() {
        Object value = attribute(WebSocketConstant.DEVICE_TYPE);
        return value == null ? null : String.valueOf(value);
    }

    public boolean isOpen() {
        return session.isOpen();
    }

    public void send(String payload) throws IOException {
        session.sendMessage(new TextMessage(payload));
    }
}
