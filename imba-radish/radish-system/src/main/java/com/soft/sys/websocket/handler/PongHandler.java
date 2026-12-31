package com.soft.sys.websocket.handler;

import com.soft.common.enums.RedisKeyPrefix;
import com.soft.common.constants.WebSocketConstant;
import com.soft.sys.enums.WebSocketOrderEnum;
import com.soft.sys.model.dto.UserDTO;
import com.soft.websocket.api.WebSocketConcreteHandler;
import com.soft.websocket.api.WsContext;
import com.soft.websocket.send.HeartBeatResponse;
import com.soft.websocket.session.WebSocketSessionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.AbstractWebSocketMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;

/**
 * @auther cyx
 *  心跳接收处理类
 * @date 2024/11/22 17:17
 **/
@Component
@Slf4j
@RequiredArgsConstructor
public class PongHandler implements WebSocketConcreteHandler<String> {

    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public void handle(WsContext context, AbstractWebSocketMessage<String> message) throws IOException {
        WebSocketSession session = context.session();
        try {
            UserDTO userDto = (UserDTO) session.getAttributes().get(WebSocketConstant.WEBSOCKET_USER);
            String deviceType = (String) session.getAttributes().get(WebSocketConstant.DEVICE_TYPE);
            String sessionKey = WebSocketSessionManager.sessionKey(userDto.getId(), deviceType);

            redisTemplate.delete(RedisKeyPrefix.PING_STATUS.getPrefix() + sessionKey);

            WebSocketSession current = WebSocketSessionManager.getSession(userDto.getId(), deviceType);
            if (current == null || current == session) {
                WebSocketSessionManager.addSession(userDto.getId(), deviceType, session);
            }

            String token = (String) session.getAttributes().get(WebSocketConstant.AUTHORIZATION);

            // 校验token是否过期，实现token无感刷新
            Long expire = redisTemplate.getExpire(RedisKeyPrefix.AUTHORIZATION_USERNAME.getPrefix() + token);
            HeartBeatResponse heartBeatSendParams = new HeartBeatResponse();
            if (expire < 60) {
                heartBeatSendParams.setRefreshFlag(true);
            }
            heartBeatSendParams.setOrder(WebSocketOrderEnum.PONG.toString());
            session.sendMessage(new TextMessage(heartBeatSendParams.toJsonString()));

        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }

    }

    @Override
    public String getOrder() {
        return WebSocketOrderEnum.PONG.toString();
    }
}
