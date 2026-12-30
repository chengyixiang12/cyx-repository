package com.soft.sys.websocket.interceptor;

import com.soft.common.constants.WebSocketConstant;
import com.soft.common.enums.DeviceTypeEnum;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.sys.model.dto.UserDTO;
import com.soft.websocket.api.WebSocketHandshakeAuthenticator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * websocket 握手鉴权：实现公共内核的 {@link WebSocketHandshakeAuthenticator} SPI。
 *
 * <p>属于认证域，依赖 Spring Security 的 UserDetailsService 与业务 UserDTO，
 * 因此留在 system 模块；内核只拿到 attributes 中的 userId / deviceType。</p>
 *
 * @auther cyx
 * @date 2024/11/21
 **/
@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketInterceptor implements WebSocketHandshakeAuthenticator {

    private final UserDetailsService userDetailsService;
    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public boolean authenticate(ServerHttpRequest request, Map<String, Object> attributes) {
        if (request instanceof ServletServerHttpRequest servletRequest) {
            String token = servletRequest.getServletRequest().getParameter(WebSocketConstant.AUTHORIZATION);
            String username = (String) redisTemplate.opsForValue().get(RedisKeyPrefix.AUTHORIZATION_USERNAME.getPrefix() + token);
            if (StringUtils.isEmpty(username)) {
                log.warn("token is expired...");
                return false;
            }
            UserDTO user = (UserDTO) userDetailsService.loadUserByUsername(username);
            // 设备类型由握手参数传入，未传时默认 web
            String deviceType = DeviceTypeEnum.normalize(
                    servletRequest.getServletRequest().getParameter(WebSocketConstant.DEVICE_TYPE));
            attributes.put(WebSocketConstant.WEBSOCKET_USER, user);
            attributes.put(WebSocketConstant.WS_USER_ID, user.getId());
            attributes.put(WebSocketConstant.AUTHORIZATION, token);
            attributes.put(WebSocketConstant.DEVICE_TYPE, deviceType);
        } else {
            log.warn("request is not ServletServerHttpRequest type");
            return false;
        }
        return true;
    }
}
