package com.soft.websocket.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * token 过期时间配置（与 system 登录/刷新使用同一配置键 {@code radish.token.expire-time}）。
 *
 * <p>token 无感刷新已下沉到 websocket 模块本地处理，需要在
 * Nacos {@code radish-common.yml}（或 {@code radish-websocket.yml}）中配置该键，
 * 与 system 的取值保持一致（dev 60000s / prod 600s）；未配置时按 600s 兜底。</p>
 *
 * @author cyx
 */
@Component
@Data
@ConfigurationProperties(prefix = "radish.token")
public class RadishTokenProperty {

    /**
     * token 过期时间（秒）
     */
    private Integer expireTime = 600;
}
