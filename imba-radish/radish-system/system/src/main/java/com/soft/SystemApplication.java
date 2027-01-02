package com.soft;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * system 业务服务：不建立 WebSocket 连接，只依赖 radish-websocket-api 的 SPI 契约，
 * classpath 上没有 WebSocket 内核实现；WS 在线状态与消息下发统一通过远程门面调用 radish-websocket。
 */
@MapperScan({"com.soft.sys.mapper", "com.soft.workflow.mapper"})
@SpringBootApplication(scanBasePackages = {"com.soft.sys", "com.soft.workflow", "com.soft.common"})
@EnableCaching
@EnableScheduling
@Slf4j
public class SystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(SystemApplication.class, args);
        log.info("radish-system started");
    }
}
