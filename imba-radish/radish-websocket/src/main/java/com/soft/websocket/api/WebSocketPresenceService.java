package com.soft.websocket.api;

import java.io.IOException;
import java.util.Set;

/**
 * 在线状态与连接生命周期门面。
 *
 * <p>业务模块（system / 工作流 / 文件 / AI 等）只依赖本接口查询在线状态、
 * 关闭会话与强制下线，不直接引用会话管理器与下线服务。</p>
 *
 * @author cyx
 */
public interface WebSocketPresenceService {

    /**
     * 指定设备类型是否在线
     */
    boolean isOnline(Long userId, String deviceType);

    /**
     * 是否有任意设备在线
     */
    boolean isOnlineAnyDevice(Long userId);

    /**
     * 关闭指定设备的会话（不清理 token）
     */
    void closeDevice(Long userId, String deviceType);

    /**
     * 关闭该用户所有设备的会话（不清理 token）
     */
    void closeSessions(Long userId);

    /**
     * 关闭全部会话，供应用优雅关闭使用
     */
    void closeAll();

    /**
     * 当前所有会话 key，格式 userId:deviceType，供心跳调度使用
     */
    Set<String> sessionKeys();

    /**
     * 强制下线：下发下线指令并清理 token / 设备记录 / 指纹 / 会话
     *
     * @param deviceType 为空表示该用户所有设备
     */
    void kick(Long userId, String deviceType, String msg) throws IOException;
}
