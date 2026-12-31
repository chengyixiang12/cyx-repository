package com.soft.sys.core.handle;

import com.soft.common.constants.GatewayIdentityConstant;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.common.constants.TokenConstant;
import com.soft.common.exception.GlobalException;
import com.soft.security.api.SecurityLogoutHandler;
import com.soft.sys.model.dto.UserDTO;
import com.soft.common.resultapi.R;
import com.soft.common.utils.ResponseUtil;
import com.soft.websocket.api.WebSocketPresenceService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * @auther cyx
 *  
 * @date 2024/10/25 23:04
 **/

@Component
@Slf4j
public class LogoutAfterSuccessHandler implements SecurityLogoutHandler {

    private final RedisTemplate<String, Object> redisTemplate;

    private final WebSocketPresenceService webSocketPresenceService;

    public LogoutAfterSuccessHandler(RedisTemplate<String, Object> redisTemplate,
                                     WebSocketPresenceService webSocketPresenceService) {
        this.redisTemplate = redisTemplate;
        this.webSocketPresenceService = webSocketPresenceService;
    }

    @Override
    public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        String authorization = authHeader == null ? null : authHeader.replaceFirst(TokenConstant.TOKEN_PREFIX, "");
        String redisKeyAuth = RedisKeyPrefix.AUTHORIZATION_USERNAME.getPrefix() + authorization;
        String username = authorization == null ? null
                : (String) redisTemplate.opsForValue().get(redisKeyAuth);
        if (StringUtils.isBlank(username)) {
            username = request.getHeader(GatewayIdentityConstant.HEADER_USER_NAME);
        }

        Long id = authentication != null && authentication.getPrincipal() instanceof UserDTO userDto
                ? userDto.getId() : null;
        if (id == null) {
            String headerUserId = request.getHeader(GatewayIdentityConstant.HEADER_USER_ID);
            if (StringUtils.isNotBlank(headerUserId)) {
                id = Long.valueOf(headerUserId);
            }
        }
        if (id == null || StringUtils.isBlank(username)) {
            throw new GlobalException("凭证已过期");
        }
        String devicesKey = RedisKeyPrefix.USER_DEVICES.getPrefix() + id;

        // 反查当前 token 对应的设备类型，只清理当前设备
        String deviceType = null;
        Map<Object, Object> devices = redisTemplate.opsForHash().entries(devicesKey);
        for (Map.Entry<Object, Object> entry : devices.entrySet()) {
            if (authorization.equals(String.valueOf(entry.getValue()))) {
                deviceType = String.valueOf(entry.getKey());
                break;
            }
        }

        Set<String> keys = new HashSet<>();
        if (authorization != null) {
            keys.add(redisKeyAuth);
            // 与 token 同生命周期的网关身份键，登出必须一并清除
            keys.add(RedisKeyPrefix.TOKEN_USER_ID.getPrefix() + authorization);
        }
        keys.add(RedisKeyPrefix.USER_INFO.getPrefix() + username);
        if (deviceType != null) {
            keys.add(RedisKeyPrefix.FINGERPRINT.getPrefix() + id + ":" + deviceType);
            redisTemplate.opsForHash().delete(devicesKey, deviceType);
            webSocketPresenceService.closeDevice(id, deviceType);
        } else {
            // 兼容旧数据：没有设备记录时，关闭该用户所有会话
            redisTemplate.delete(devicesKey);
            webSocketPresenceService.closeSessions(id);
        }

        redisTemplate.delete(keys);

        ResponseUtil.writeMsg(response, HttpStatus.OK.value(), R.ok("注销成功"));
    }
}
