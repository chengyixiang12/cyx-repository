package com.soft.common.utils;

import com.soft.common.constants.IpConstant;
import com.soft.common.constants.RegexConstant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * @auther cyx
 *  通用工具类
 * @date 2024/11/7 17:49
 **/

@Valid
public class CommonUtil {

    // 定义各类字符池
    private static final String UPPER_CASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LOWER_CASE = "abcdefghijklmnopqrstuvwxyz";
    private static final String DIGITS = "0123456789";
    private static final String SYMBOLS = "!@#$%^&*()_+-=[]{}|;:,.<>?";
    // 合并所有字符池
    private static final String ALL_CHARACTERS = UPPER_CASE + LOWER_CASE + DIGITS + SYMBOLS;

    // 安全随机数生成器
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    /**
     * 生成随机数
     *
     * @param length
     * @return
     */
    public static String generate(Integer length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            double random = ThreadLocalRandom.current().nextDouble() * 10;
            sb.append((int) random);
        }
        return sb.toString();
    }

    /**
     * 生成12位随机密码
     * @return 符合要求的12位随机密码
     */
    public static String generatePassword() {
        int passwordLength = 12;
        List<Character> passwordChars = new ArrayList<>(passwordLength);

        // 1. 保底分配：每类字符至少1位，确保包含所有类型
        passwordChars.add(getRandomChar(UPPER_CASE));  // 大写字母
        passwordChars.add(getRandomChar(LOWER_CASE));  // 小写字母
        passwordChars.add(getRandomChar(DIGITS));      // 数字
        passwordChars.add(getRandomChar(SYMBOLS));     // 符号

        // 2. 填充剩余8位：从所有字符中随机选取
        for (int i = 4; i < passwordLength; i++) {
            passwordChars.add(getRandomChar(ALL_CHARACTERS));
        }

        // 3. 打乱字符顺序，避免固定位置的字符类型可被猜测
        Collections.shuffle(passwordChars, SECURE_RANDOM);

        // 4. 将字符列表转为字符串
        StringBuilder password = new StringBuilder();
        for (char c : passwordChars) {
            password.append(c);
        }

        return password.toString();
    }

    /**
     * 从指定字符池中随机获取一个字符
     * @param charPool 字符池
     * @return 随机字符
     */
    private static char getRandomChar(String charPool) {
        int randomIndex = SECURE_RANDOM.nextInt(charPool.length());
        return charPool.charAt(randomIndex);
    }

    /**
     * 获取客户端真实 IP。
     *
     * <p>由 Nginx 使用 {@code proxy_set_header X-Forwarded-For $remote_addr;} 覆盖客户端传入的头，
     * Tomcat RemoteIpValve（{@code forward-headers-strategy: native}）据此解析出真实客户端 IP
     * 并写入 {@code request.getRemoteAddr()}。服务端只取 {@code getRemoteAddr()}，
     * 不采信客户端传入的任何 IP 请求头，避免伪造。
     *
     * @param request 请求
     * @return 客户端 IP；无法解析时返回 null
     */
    public static String getIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        return normalizeIp(request.getRemoteAddr());
    }

    /**
     * 清洗并校验 IP，剔除方括号、IPv6 zone id 及非法值
     */
    private static String normalizeIp(String raw) {
        if (raw == null) {
            return null;
        }
        String ip = raw.trim();
        if (ip.startsWith("[") && ip.endsWith("]")) {
            ip = ip.substring(1, ip.length() - 1).trim();
        }
        int zoneIndex = ip.indexOf(IpConstant.IPV6_ZONE_SEPARATOR);
        if (zoneIndex >= 0) {
            ip = ip.substring(0, zoneIndex);
        }
        return isValidIp(ip) ? ip : null;
    }

    private static boolean isValidIp(String ip) {
        if (ip == null || ip.isEmpty()) {
            return false;
        }
        return ip.indexOf(':') >= 0 ? isValidIpv6(ip) : ip.matches(RegexConstant.IPV4);
    }

    private static boolean isValidIpv6(String ip) {
        int doubleColon = ip.indexOf(IpConstant.IPV6_COMPRESS);
        if (doubleColon >= 0 && ip.indexOf(IpConstant.IPV6_COMPRESS, doubleColon + 2) >= 0) {
            return false;
        }
        String left = doubleColon >= 0 ? ip.substring(0, doubleColon) : ip;
        String right = doubleColon >= 0 ? ip.substring(doubleColon + 2) : "";
        int groups = 0;
        if (!left.isEmpty()) {
            int count = countIpv6Groups(left, doubleColon < 0);
            if (count < 0) {
                return false;
            }
            groups += count;
        }
        if (!right.isEmpty()) {
            int count = countIpv6Groups(right, true);
            if (count < 0) {
                return false;
            }
            groups += count;
        }
        return doubleColon >= 0 ? groups <= 7 : groups == 8;
    }

    /**
     * 统计 IPv6 地址片段占用的 16 位组数（内嵌 IPv4 占 2 组），非法返回 -1
     */
    private static int countIpv6Groups(String segment, boolean allowEmbeddedIpv4) {
        String[] tokens = segment.split(":", -1);
        int groups = 0;
        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i];
            if (token.isEmpty()) {
                return -1;
            }
            if (token.indexOf('.') >= 0) {
                if (!allowEmbeddedIpv4 || i != tokens.length - 1 || !token.matches(RegexConstant.IPV4)) {
                    return -1;
                }
                groups += 2;
            } else {
                if (!token.matches(RegexConstant.IPV6_GROUP)) {
                    return -1;
                }
                groups++;
            }
        }
        return groups;
    }
}
