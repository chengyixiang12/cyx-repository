package com.soft.websocket.internal;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.PostExchange;

import java.util.Set;

/**
 * {@code radish-websocket} 的 {@code /internal/ws/**} 内部端点契约（声明式 HTTP 接口）。
 *
 * <p>契约归服务提供方（{@code websocket-api}），调用方依赖本接口即可，由
 * {@code com.soft.common.http.HttpServiceClientFactory} 基于 {@code RestClient}
 * 生成代理，服务实例经服务发现拦截器解析；调用方不再自行拼 URL。</p>
 *
 * <p>显式声明 {@code @RequestParam} 名称，避免依赖 {@code -parameters} 编译选项；
 * 文本负载统一 UTF-8，防止 {@code StringHttpMessageConverter} 落到默认 ISO-8859-1 导致中文乱码。</p>
 *
 * @author cyx
 */
public interface WsInternalApi {

    @PostExchange(value = "/sendToUser", contentType = "text/plain;charset=UTF-8")
    void sendToUser(@RequestParam("userId") Long userId, @RequestBody String payload);

    @PostExchange(value = "/sendToDevice", contentType = "text/plain;charset=UTF-8")
    void sendToDevice(@RequestParam("userId") Long userId,
                      @RequestParam("deviceType") String deviceType,
                      @RequestBody String payload);

    @PostExchange("/kick")
    void kick(@RequestParam("userId") Long userId,
              @RequestParam("deviceType") String deviceType,
              @RequestParam("msg") String msg);

    @GetExchange("/online")
    boolean isOnline(@RequestParam("userId") Long userId,
                     @RequestParam("deviceType") String deviceType);

    @GetExchange("/onlineAny")
    boolean isOnlineAnyDevice(@RequestParam("userId") Long userId);

    @PostExchange("/closeDevice")
    void closeDevice(@RequestParam("userId") Long userId,
                     @RequestParam("deviceType") String deviceType);

    @PostExchange("/closeSessions")
    void closeSessions(@RequestParam("userId") Long userId);

    @PostExchange("/closeAll")
    void closeAll();

    @GetExchange("/sessionKeys")
    Set<String> sessionKeys();

    @PostExchange("/updateToken")
    void updateToken(@RequestParam("userId") Long userId,
                     @RequestParam("deviceType") String deviceType,
                     @RequestParam("token") String token);
}
