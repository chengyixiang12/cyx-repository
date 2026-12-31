package com.soft.gateway.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 网关鉴权白名单。
 *
 * <p>配置前缀沿用单体的 {@code spring.security.permit}，便于直接复用原有 yml 片段；
 * 网关本身并未引入 spring-security，这里只是一个普通的配置属性。</p>
 *
 * @author cyx
 */
@Component
@Data
@ConfigurationProperties(prefix = "spring.security.permit")
public class AuthorizationIgnoreProperty {

    private List<String> url = new ArrayList<>();
}
