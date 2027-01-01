package com.soft.sys.websocket.remote;

import lombok.extern.slf4j.Slf4j;

import java.util.function.Supplier;

/**
 * 服务间调用的容错包装。
 *
 * <p>WS 连接服务不可用时不能拖垮登录、编辑用户、工作流等业务主链路，
 * 因此下发类调用只记日志，查询类调用返回兜底值。所有门面共用本类，
 * 不再在每个方法里重复 {@code try/catch}。</p>
 *
 * @author cyx
 */
@Slf4j
public final class RemoteWsFallback {

    private RemoteWsFallback() {
    }

    public static void run(String path, Runnable call) {
        try {
            call.run();
        } catch (Exception e) {
            log.error("调用 WS 服务内部接口失败: path={}", path, e);
        }
    }

    public static <T> T get(String path, Supplier<T> call, T fallback) {
        try {
            T result = call.get();
            return result == null ? fallback : result;
        } catch (Exception e) {
            log.error("调用 WS 服务内部接口失败: path={}", path, e);
            return fallback;
        }
    }
}
