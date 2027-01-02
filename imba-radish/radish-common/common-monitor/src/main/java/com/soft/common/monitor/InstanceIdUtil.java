package com.soft.common.monitor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;

import java.net.InetAddress;

/**
 * @author cyx
 * @description 实例标识生成：ip:port，供采集器与上报客户端共用
 * @date 2027-01-02
 */
@Slf4j
public final class InstanceIdUtil {

    private InstanceIdUtil() {
    }

    public static String resolve(Environment environment) {
        try {
            String host = InetAddress.getLocalHost().getHostAddress();
            String port = environment.getProperty("server.port", "0");
            return host + ":" + port;
        } catch (Exception e) {
            log.debug("获取本机 IP 失败，使用默认实例标识", e);
            return "unknown:" + environment.getProperty("server.port", "0");
        }
    }
}
