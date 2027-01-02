package com.soft.common.config;

import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MinIO 对象存储客户端配置。
 *
 * <p>仅在使用方 classpath 存在 MinIO SDK 且配置了 {@code minio.url} 时生效，
 * 未使用对象存储的服务（如 business）扫描 {@code com.soft.common} 不会触发装配。</p>
 *
 * @author cyx
 * @date 2025-05-29
 */
@Configuration
@RequiredArgsConstructor
@ConditionalOnClass(MinioClient.class)
@ConditionalOnProperty(prefix = "minio", name = "url")
public class MinioConfig {

    private final MinioProperty minioProperty;

    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
                .endpoint(minioProperty.getUrl())
                .credentials(minioProperty.getAccessKey(), minioProperty.getSecretKey())
                .build();
    }
}
