package com.soft.common.utils;

import com.soft.common.constants.IpConstant;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 客户端 IP 解析测试：服务端只取 Tomcat 解析后的 getRemoteAddr()，不采信客户端请求头
 */
class CommonUtilTest {

    private static HttpServletRequest request(String remoteAddr, String xff) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRemoteAddr()).thenReturn(remoteAddr);
        when(request.getHeader(IpConstant.HEADER_X_FORWARDED_FOR)).thenReturn(xff);
        return request;
    }

    @Test
    void returnsRemoteAddr() {
        assertEquals("203.0.113.10", CommonUtil.getIp(request("203.0.113.10", "203.0.113.10")));
    }

    @Test
    void ignoresForgedXff() {
        assertEquals("203.0.113.10", CommonUtil.getIp(request("203.0.113.10", "8.8.8.8")));
        assertEquals("203.0.113.10", CommonUtil.getIp(request("203.0.113.10", "8.8.8.8, 1.1.1.1")));
    }

    @Test
    void normalizesIpv6() {
        assertEquals("2001:db8::1", CommonUtil.getIp(request("2001:db8::1", null)));
        assertEquals("fe80::1", CommonUtil.getIp(request("[fe80::1%eth0]", null)));
    }

    @Test
    void invalidRemoteAddrReturnsNull() {
        assertNull(CommonUtil.getIp(request("unknown", "8.8.8.8")));
        assertNull(CommonUtil.getIp(request(null, null)));
    }

    /**
     * 项目 surefire 默认 skipTests=true，可通过 main 直接执行全部用例做逻辑验证
     */
    public static void main(String[] args) {
        CommonUtilTest test = new CommonUtilTest();
        List<Runnable> cases = List.of(
                test::returnsRemoteAddr,
                test::ignoresForgedXff,
                test::normalizesIpv6,
                test::invalidRemoteAddrReturnsNull
        );
        for (Runnable caseItem : cases) {
            caseItem.run();
        }
        System.out.println("CommonUtilTest: " + cases.size() + " cases passed");
    }
}
