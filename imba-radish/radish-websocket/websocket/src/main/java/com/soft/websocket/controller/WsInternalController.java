package com.soft.websocket.controller;

import com.soft.common.constants.WebSocketConstant;
import com.soft.websocket.api.WebSocketMessageSender;
import com.soft.websocket.api.WebSocketPresenceService;
import com.soft.websocket.session.WebSocketSessionManager;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Set;

/**
 * WS 服务内部接口：供业务模块通过远程门面调用在线状态与消息下发能力。
 *
 * <p>仅服务间经 {@code WsInternalApi} 声明式契约调用；网关路由只覆盖 {@code /system/**}
 * 与 {@code /ws/**}，不对外暴露 {@code /internal/**}。</p>
 *
 * @author cyx
 */
@RestController
@RequestMapping(value = "/internal/ws")
@RequiredArgsConstructor
public class WsInternalController {

    private final WebSocketPresenceService webSocketPresenceService;

    private final WebSocketMessageSender webSocketMessageSender;

    @PostMapping(value = "/sendToUser")
    public void sendToUser(@RequestParam Long userId, @RequestBody String payload) {
        webSocketMessageSender.sendToUser(userId, payload);
    }

    @PostMapping("/sendToDevice")
    public void sendToDevice(@RequestParam Long userId, @RequestParam String deviceType,
                             @RequestBody String payload) {
        webSocketMessageSender.sendToDevice(userId, deviceType, payload);
    }

    @PostMapping("/kick")
    public void kick(@RequestParam Long userId, @RequestParam(required = false) String deviceType,
                     @RequestParam(required = false) String msg) throws IOException {
        webSocketPresenceService.kick(userId, deviceType, msg);
    }

    @GetMapping("/online")
    public boolean isOnline(@RequestParam Long userId, @RequestParam String deviceType) {
        return webSocketPresenceService.isOnline(userId, deviceType);
    }

    @GetMapping("/onlineAny")
    public boolean isOnlineAnyDevice(@RequestParam Long userId) {
        return webSocketPresenceService.isOnlineAnyDevice(userId);
    }

    @PostMapping("/closeDevice")
    public void closeDevice(@RequestParam Long userId, @RequestParam String deviceType) {
        webSocketPresenceService.closeDevice(userId, deviceType);
    }

    @PostMapping("/closeSessions")
    public void closeSessions(@RequestParam Long userId) {
        webSocketPresenceService.closeSessions(userId);
    }

    @PostMapping("/closeAll")
    public void closeAll() {
        webSocketPresenceService.closeAll();
    }

    @GetMapping("/sessionKeys")
    public Set<String> sessionKeys() {
        return webSocketPresenceService.sessionKeys();
    }

    /**
     * token 无感刷新后同步更新连接 attributes，供后续心跳检查使用
     */
    @PostMapping("/updateToken")
    public void updateToken(@RequestParam Long userId, @RequestParam String deviceType,
                            @RequestParam String token) {
        WebSocketSession session = WebSocketSessionManager.getSession(userId, deviceType);
        if (session != null) {
            session.getAttributes().put(WebSocketConstant.AUTHORIZATION, token);
        }
    }
}
