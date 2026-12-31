package com.soft.gateway.filter;

import com.soft.common.constants.GatewayIdentityConstant;
import com.soft.common.constants.TokenConstant;
import com.soft.common.constants.WebSocketConstant;
import com.soft.common.enums.ResultEnum;
import com.soft.common.resultapi.R;
import com.soft.gateway.auth.GatewayIdentity;
import com.soft.gateway.auth.GatewayIdentityResolver;
import com.soft.gateway.constant.GatewayConstant;
import com.soft.gateway.properties.AuthorizationIgnoreProperty;
import com.soft.gateway.util.GatewayResponseWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 网关统一 token 鉴权（WebFlux GlobalFilter）。
 *
 * <p>由单体 {@code AuthorizationVerifyFilter} 的语义适配而来，差异：
 * <ul>
 *   <li>不引入 Spring Security / {@code UserDetailsService}，网关只做「认证」，权限判定留在业务服务；</li>
 *   <li>身份由 {@link GatewayIdentityResolver} 从共享 Redis 响应式解析；</li>
 *   <li>身份头通过 {@code ServerWebExchange} 注入下游请求；白名单请求一律剥离客户端伪造的同名头；</li>
 *   <li>白名单由本过滤器判断，不再依赖 {@code SecurityFilterChain}；</li>
 *   <li>{@code /ws/**} 握手不进白名单，改从 query 取 {@code Authorization} 在网关前置校验，
 *       避免 {@code WebsocketRoutingFilter} 先回 101 再由 WS 服务断开；WS 服务仍保留握手鉴权做纵深防御。</li>
 * </ul>
 * 顺序：RateLimitGlobalFilter → AuthorizationGlobalFilter → Gateway 路由转发。
 *
 * @author cyx
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthorizationGlobalFilter implements GlobalFilter, Ordered {

    private final GatewayIdentityResolver identityResolver;

    private final AuthorizationIgnoreProperty authorizationIgnoreProperty;

    private final PathMatcher pathMatcher = new AntPathMatcher();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().pathWithinApplication().value();
        if (pathMatcher.match(GatewayConstant.WS_PATH_PATTERN, path)) {
            return authenticateWebSocket(exchange, chain);
        }
        if (isPermit(path)) {
            // 白名单同样要剥离客户端伪造的身份头：下游只信任网关写入的值
            return chain.filter(stripIdentityHeaders(exchange));
        }

        String token = resolveToken(exchange.getRequest());
        if (token == null) {
            log.info("非法鉴权或缺少 token");
            return GatewayResponseWriter.write(exchange.getResponse(), HttpStatus.UNAUTHORIZED,
                    R.fail(ResultEnum.NOT_AUTHENTICATION));
        }

        return identityResolver.resolve(token)
                .switchIfEmpty(Mono.defer(() -> {
                    log.info("{}，鉴权过期", token);
                    return GatewayResponseWriter.write(exchange.getResponse(), HttpStatus.UNAUTHORIZED,
                            R.fail(ResultEnum.AUTHENTICATION_FAIL)).then(Mono.empty());
                }))
                .flatMap(identity -> chain.filter(withIdentity(exchange, identity)));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 20;
    }

    private boolean isPermit(String path) {
        return authorizationIgnoreProperty.getUrl().stream()
                .anyMatch(pattern -> pathMatcher.match(pattern, path));
    }

    /**
     * WS 握手前置校验：浏览器 WebSocket API 不能自定义请求头，
     * token 只能放 query，故从 query 取 Authorization 复用同一套身份解析。
     * 校验失败直接返回 401，避免先回 101 再由 WS 服务断开。
     */
    private Mono<Void> authenticateWebSocket(ServerWebExchange exchange, GatewayFilterChain chain) {
        String token = exchange.getRequest().getQueryParams().getFirst(WebSocketConstant.AUTHORIZATION);
        if (token == null || token.isBlank()) {
            log.info("websocket 握手缺少 token");
            return GatewayResponseWriter.write(exchange.getResponse(), HttpStatus.UNAUTHORIZED,
                    R.fail(ResultEnum.NOT_AUTHENTICATION));
        }
        return identityResolver.resolve(token)
                .switchIfEmpty(Mono.defer(() -> {
                    log.info("websocket 握手 token 无效或已过期");
                    return GatewayResponseWriter.write(exchange.getResponse(), HttpStatus.UNAUTHORIZED,
                            R.fail(ResultEnum.AUTHENTICATION_FAIL)).then(Mono.empty());
                }))
                .flatMap(identity -> chain.filter(stripIdentityHeaders(exchange)));
    }

    /**
     * 取 Bearer token；无前缀或前缀非法一律视为未认证。
     */
    private String resolveToken(ServerHttpRequest request) {
        String header = request.getHeaders().getFirst(WebSocketConstant.AUTHORIZATION);
        if (header == null || !header.startsWith(TokenConstant.TOKEN_PREFIX)) {
            return null;
        }
        String token = header.substring(TokenConstant.TOKEN_PREFIX_LENGTH);
        return token.isBlank() ? null : token;
    }

    private ServerWebExchange stripIdentityHeaders(ServerWebExchange exchange) {
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(GatewayIdentityConstant.HEADER_USER_ID);
                    headers.remove(GatewayIdentityConstant.HEADER_USER_NAME);
                }).build();
        return exchange.mutate().request(request).build();
    }

    private ServerWebExchange withIdentity(ServerWebExchange exchange, GatewayIdentity identity) {
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(GatewayIdentityConstant.HEADER_USER_ID);
                    headers.remove(GatewayIdentityConstant.HEADER_USER_NAME);
                    headers.set(GatewayIdentityConstant.HEADER_USER_ID, String.valueOf(identity.userId()));
                    headers.set(GatewayIdentityConstant.HEADER_USER_NAME, identity.username());
                }).build();
        return exchange.mutate().request(request).build();
    }
}
