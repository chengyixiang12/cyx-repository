package com.soft.websocket.handler;

import com.alibaba.fastjson2.JSON;
import com.soft.common.constants.WebSocketConstant;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.websocket.api.WebSocketConcreteHandler;
import com.soft.websocket.api.WsContext;
import com.soft.websocket.enums.WebSocketOrderEnum;
import com.soft.websocket.send.HeartBeatResponse;
import com.soft.websocket.session.WebSocketSessionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.AbstractWebSocketMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;

/**
 * 心跳回复处理类（客户端 -&gt; 服务端）：清除 PING 状态标记并回写 PONG，
 * token 即将过期时通过 refreshFlag 通知前端无感刷新。
 *
 * <p>与 {@link PingHandler}、{@code SendPingAsync} 共同构成内核心跳闭环，
 * 属于框架级指令处理器，不依赖任何业务 UserDTO。</p>
 *
 * @author cyx
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class PongHandler implements WebSocketConcreteHandler<String> {

    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public void handle(WsContext context, AbstractWebSocketMessage<String> message) throws IOException {
        Long userId = context.userId();
        String deviceType = context.deviceType();
        if (userId == null || deviceType == null) {
            log.warn("PONG 缺少用户身份，忽略处理");
            return;
        }

        String sessionKey = WebSocketSessionManager.sessionKey(userId, deviceType);
        redisTemplate.delete(RedisKeyPrefix.PING_STATUS.getPrefix() + sessionKey);

        WebSocketSession current = WebSocketSessionManager.getSession(userId, deviceType);
        if (current == null || current == context.session()) {
            WebSocketSessionManager.addSession(userId, deviceType, context.session());
        }

        Object token = context.attribute(WebSocketConstant.AUTHORIZATION);
        boolean refreshFlag = false;
        if (token != null) {
            Long expire = redisTemplate.getExpire(
                    RedisKeyPrefix.AUTHORIZATION_USERNAME.getPrefix() + token);
            refreshFlag = expire != null && expire >= 0 && expire < 60;
        }

        HeartBeatResponse response = new HeartBeatResponse();
        response.setOrder(WebSocketOrderEnum.PONG.getCode());
        response.setRefreshFlag(refreshFlag);
        context.send(JSON.toJSONString(response));
    }

    @Override
    public String getOrder() {
        return WebSocketOrderEnum.PONG.getCode();
    }
}
