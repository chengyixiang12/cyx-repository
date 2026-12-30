package com.soft.websocket.decorator;

import com.soft.common.enums.RedisKeyPrefix;
import com.soft.websocket.api.WsContext;
import com.soft.websocket.session.WebSocketSessionManager;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.WebSocketHandlerDecorator;

/**
 * websocket 装饰器，用于处理连接建立与断开时的会话登记。
 *
 * <p>只依赖 {@link WsContext} 暴露的用户 ID / 设备类型，不接触业务 UserDTO，
 * 因此可随内核一起被各服务复用。</p>
 *
 * @auther cyx
 * @date 2024/11/21 23:12
 **/
@Slf4j
public class CustomWebSocketHandlerDecorator extends WebSocketHandlerDecorator {

    private final RedisTemplate<String, Object> redisTemplate;

    public CustomWebSocketHandlerDecorator(WebSocketHandler delegate, RedisTemplate<String, Object> redisTemplate) {
        super(delegate);
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        WsContext context = WsContext.of(session);
        Long userId = context.userId();
        String deviceType = context.deviceType();
        if (userId == null) {
            log.warn("websocket 握手属性缺少 ws_user_id，拒绝登记会话");
            return;
        }
        String sessionKey = WebSocketSessionManager.sessionKey(userId, deviceType);
        // 删除上一次连接的ping状态
        redisTemplate.delete(RedisKeyPrefix.PING_STATUS.getPrefix() + sessionKey);
        // 同一设备类型只保留一个连接，关闭旧连接后登记新连接
        WebSocketSessionManager.removeSession(userId, deviceType);
        WebSocketSessionManager.addSession(userId, deviceType, session);
        log.info("{} connected, deviceType={}", userId, deviceType);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, @NonNull CloseStatus closeStatus) {
        WsContext context = WsContext.of(session);
        Long userId = context.userId();
        String deviceType = context.deviceType();
        if (userId == null) {
            return;
        }
        String sessionKey = WebSocketSessionManager.sessionKey(userId, deviceType);
        // 只有当前连接仍是缓存中的连接时才移除，避免旧连接关闭误删同类型新连接
        if (WebSocketSessionManager.getSession(userId, deviceType) == session) {
            WebSocketSessionManager.removeSession(userId, deviceType);
            redisTemplate.delete(RedisKeyPrefix.PING_STATUS.getPrefix() + sessionKey);
        }
        log.info("{} connect closed, deviceType={}", userId, deviceType);
    }


}
