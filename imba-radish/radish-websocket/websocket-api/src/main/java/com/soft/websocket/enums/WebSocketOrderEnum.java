package com.soft.websocket.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * WebSocket 指令集（唯一事实源）。
 *
 * <p>每条指令声明：协议编码 {@link #code}、处理层级 {@link #scope}、归属模块
 * {@link #module}，以及是否允许客户端上行 {@link #clientUpstream}。
 * 连接服务按 {@code scope + module} 路由：内核指令本地处理，业务指令转发到归属业务服务；
 * 仅服务端下发的指令即使出现在白名单中也不允许客户端上行。</p>
 *
 * <p>消费方：radish-websocket（路由/白名单校验）、radish-system（业务 handler）、
 * 以及后续新增的业务模块。</p>
 *
 * @author cyx
 */
@Getter
public enum WebSocketOrderEnum {

    /**
     * 心跳发起（服务端 -> 客户端，PingHandler 也接受客户端上行）
     */
    PING("PING", WebSocketOrderScope.KERNEL, null, true),

    /**
     * 心跳回复（客户端 -> 服务端，PongHandler 回复带 refreshFlag 的 PONG）
     */
    PONG("PONG", WebSocketOrderScope.KERNEL, null, true),

    /**
     * 强制下线（仅服务端下发，客户端上行会被拒绝）
     */
    FORCE_OFFLINE("FORCE_OFFLINE", WebSocketOrderScope.KERNEL, null, false),

    /**
     * 人工智能对话（上行问答，下行流式回答）
     */
    AI("AI", WebSocketOrderScope.BUSINESS, WebSocketModule.SYSTEM, true),

    /**
     * 刷新 token（客户端在 PONG.refreshFlag 时上行，由连接服务本地 RefreshTokenHandler 处理）
     */
    REFRESH_TOKEN("REFRESH_TOKEN", WebSocketOrderScope.KERNEL, null, true),

    /**
     * 工作流通知（仅服务端下发，客户端上行会被拒绝）
     */
    WORKFLOW_NOTIFY("WORKFLOW_NOTIFY", WebSocketOrderScope.BUSINESS, WebSocketModule.SYSTEM, false);

    /**
     * 指令编码（线上传输值，与枚举名解耦）
     */
    private final String code;

    /**
     * 处理层级：内核本地处理 / 业务模块处理
     */
    private final WebSocketOrderScope scope;

    /**
     * 归属模块（仅业务指令有值）
     */
    private final WebSocketModule module;

    /**
     * 是否允许客户端上行；false 表示仅服务端下发
     */
    private final boolean clientUpstream;

    private static final Map<String, WebSocketOrderEnum> BY_CODE = Arrays.stream(values())
            .collect(Collectors.toUnmodifiableMap(WebSocketOrderEnum::getCode, Function.identity()));

    WebSocketOrderEnum(String code, WebSocketOrderScope scope, WebSocketModule module, boolean clientUpstream) {
        this.code = code;
        this.scope = scope;
        this.module = module;
        this.clientUpstream = clientUpstream;
    }

    /**
     * 按协议编码查找指令；未定义返回空
     */
    public static Optional<WebSocketOrderEnum> fromCode(String code) {
        return code == null ? Optional.empty() : Optional.ofNullable(BY_CODE.get(code));
    }

    /**
     * 是否为业务指令（需转发到业务服务处理）
     */
    public boolean isBusiness() {
        return scope == WebSocketOrderScope.BUSINESS;
    }
}
