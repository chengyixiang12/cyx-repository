package com.soft.gateway.config;

import com.soft.common.enums.ResultEnum;
import com.soft.common.resultapi.R;
import com.soft.gateway.util.GatewayResponseWriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;

/**
 * 网关统一异常响应（WebFlux）。
 *
 * <p>覆盖 Boot 的 {@code DefaultErrorWebExceptionHandler}（order -1），把异常转成与单体一致的
 * {@link R} 结构；下游连接失败单独映射为 503，避免前端只看到 Spring 默认错误体。</p>
 *
 * @author cyx
 */
@Slf4j
@Component
@Order(-2)
public class GatewayErrorWebExceptionHandler implements ErrorWebExceptionHandler {

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }
        log.error("网关请求处理失败: {}", ex.getMessage());
        if (hasCause(ex) || isServiceUnavailable(ex)) {
            return GatewayResponseWriter.write(exchange.getResponse(), HttpStatus.SERVICE_UNAVAILABLE,
                    R.fail("下游服务暂不可用，请稍后再试"));
        }
        return GatewayResponseWriter.write(exchange.getResponse(), HttpStatus.INTERNAL_SERVER_ERROR,
                R.fail(ResultEnum.FAIL_NORMAL));
    }

    private boolean isServiceUnavailable(Throwable throwable) {
        for (Throwable t = throwable; t != null; t = t.getCause()) {
            if (t instanceof ResponseStatusException rse
                    && rse.getStatusCode().value() == HttpStatus.SERVICE_UNAVAILABLE.value()) {
                return true;
            }
        }
        return false;
    }

    private boolean hasCause(Throwable throwable) {
        for (Throwable t = throwable; t != null; t = t.getCause()) {
            if (t instanceof ConnectException) {
                return true;
            }
        }
        return false;
    }
}
