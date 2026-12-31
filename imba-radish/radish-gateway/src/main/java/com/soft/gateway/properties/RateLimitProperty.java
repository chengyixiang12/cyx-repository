package com.soft.gateway.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 网关限流配置（滑动窗口，按客户端 IP）。
 *
 * @author cyx
 */
@Component
@Data
@ConfigurationProperties(prefix = "rate-limit")
public class RateLimitProperty {

    private Boolean enable = false;

    private Long maxRequest = 50L;

    private Long windowSize = 1L;

    private Permit permit = new Permit();

    @Data
    public static class Permit {

        private List<String> url = new ArrayList<>();
    }
}
