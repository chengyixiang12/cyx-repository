package com.soft.gateway.filter;

import com.soft.common.enums.RedisKeyPrefix;
import com.soft.common.enums.ResultEnum;
import com.soft.common.resultapi.R;
import com.soft.gateway.constant.GatewayConstant;
import com.soft.gateway.properties.RateLimitProperty;
import com.soft.gateway.util.GatewayResponseWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.net.InetSocketAddress;
import java.util.concurrent.TimeUnit;

/**
 * 网关入口限流（WebFlux GlobalFilter，滑动窗口按客户端 IP）。
 *
 * <p>置于鉴权之前，避免无效 token 的请求消耗额外资源。同步 Redis 操作放到
 * {@link Schedulers#boundedElastic()}，Redis 异常时放行（限流不应拖垮网关）。</p>
 *
 * @author cyx
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitGlobalFilter implements GlobalFilter, Ordered {

    private final RedisTemplate<String, Object> redisTemplate;

    private final RateLimitProperty rateLimitProperty;

    private final PathMatcher pathMatcher = new AntPathMatcher();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!Boolean.TRUE.equals(rateLimitProperty.getEnable())) {
            return chain.filter(exchange);
        }

        String path = exchange.getRequest().getPath().pathWithinApplication().value();
        if (rateLimitProperty.getPermit().getUrl().stream()
                .anyMatch(pattern -> pathMatcher.match(pattern, path))) {
            return chain.filter(exchange);
        }

        return Mono.fromCallable(() -> allow(exchange))
                .subscribeOn(Schedulers.boundedElastic())
                .onErrorResume(e -> {
                    log.error("网关限流检查失败，放行: {}", e.getMessage());
                    return Mono.just(true);
                })
                .flatMap(allowed -> Boolean.TRUE.equals(allowed) ? chain.filter(exchange)
                        : GatewayResponseWriter.write(exchange.getResponse(), HttpStatus.FORBIDDEN,
                                R.fail(ResultEnum.RATE_LIMIT)));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }

    private boolean allow(ServerWebExchange exchange) {
        String key = RedisKeyPrefix.RATE_LIMIT_KEY.getPrefix() + clientIp(exchange.getRequest());
        long currentTimestamp = System.currentTimeMillis();
        Long requestCount = redisTemplate.opsForZSet()
                .count(key, currentTimestamp - rateLimitProperty.getWindowSize() * 1000L, currentTimestamp);
        if (requestCount != null && requestCount >= rateLimitProperty.getMaxRequest()) {
            // 与单体保持一致的 403，避免前端拦截器对状态码的既有约定被破坏
            return false;
        }
        redisTemplate.opsForZSet().add(key, String.valueOf(currentTimestamp), currentTimestamp);
        redisTemplate.expire(key, rateLimitProperty.getWindowSize(), TimeUnit.SECONDS);
        return true;
    }

    private String clientIp(ServerHttpRequest request) {
        String forwarded = request.getHeaders().getFirst(GatewayConstant.HEADER_X_FORWARDED_FOR);
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        InetSocketAddress address = request.getRemoteAddress();
        return address == null ? "unknown" : address.getAddress().getHostAddress();
    }
}
