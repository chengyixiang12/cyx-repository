package com.soft.module.config;

import com.soft.common.http.HttpServiceClientFactory;
import com.soft.module.security.RemotePermissionProvider;
import com.soft.security.api.PermissionProvider;
import com.soft.security.api.PrincipalResolver;
import com.soft.security.constant.SecurityConstant;
import com.soft.security.redis.RedisPrincipalResolver;
import com.soft.sys.internal.PermissionInternalApi;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * business 安全能力装配，由配置开关控制：
 *
 * <ul>
 *     <li>{@code security.principal.source=redis}：读共享主体缓存装配安全上下文</li>
 *     <li>{@code security.permission.source=remote}：经 system 内部端点判定方法级权限</li>
 * </ul>
 *
 * <p>未开启时保持 common-security 默认行为（轻量主体 + 权限判定放行），便于本地无 Redis / system 时启动。</p>
 *
 * @author cyx
 */
@Configuration(proxyBeanMethods = false)
public class SecurityBusinessConfig {

    @Bean
    @ConditionalOnProperty(prefix = SecurityConstant.PRINCIPAL_SOURCE_PROPERTY_PREFIX,
            name = "source", havingValue = SecurityConstant.SOURCE_REDIS)
    public PrincipalResolver redisPrincipalResolver(StringRedisTemplate stringRedisTemplate) {
        return new RedisPrincipalResolver(stringRedisTemplate);
    }

    @Bean
    @ConditionalOnProperty(prefix = SecurityConstant.PERMISSION_SOURCE_PROPERTY_PREFIX,
            name = "source", havingValue = SecurityConstant.SOURCE_REMOTE)
    public PermissionInternalApi permissionInternalApi(LoadBalancerClient loadBalancerClient) {
        return HttpServiceClientFactory.create(PermissionInternalApi.class, loadBalancerClient,
                "radish-system", "/internal/permission");
    }

    @Bean
    @ConditionalOnProperty(prefix = SecurityConstant.PERMISSION_SOURCE_PROPERTY_PREFIX,
            name = "source", havingValue = SecurityConstant.SOURCE_REMOTE)
    public PermissionProvider remotePermissionProvider(PermissionInternalApi permissionInternalApi) {
        return new RemotePermissionProvider(permissionInternalApi);
    }
}
