package com.soft.gateway.util;

import com.alibaba.fastjson2.JSON;
import com.soft.common.resultapi.R;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

/**
 * WebFlux 网关的 JSON 响应写入。
 *
 * <p>common 的 {@code ResponseUtil} 依赖 Servlet 的 {@code HttpServletResponse}，
 * 在响应式栈不可用；此处用 {@link ServerHttpResponse} + {@link DataBuffer} 写出同样的 {@link R} 结构。</p>
 *
 * @author cyx
 */
public final class GatewayResponseWriter {

    private GatewayResponseWriter() {
    }

    public static Mono<Void> write(ServerHttpResponse response, HttpStatus status, R<Object> body) {
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] payload = JSON.toJSONString(body).getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = response.bufferFactory().wrap(payload);
        return response.writeWith(Mono.just(buffer));
    }
}
