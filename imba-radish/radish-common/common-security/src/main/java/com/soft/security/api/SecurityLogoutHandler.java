package com.soft.security.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;

/**
 * 登出清理 SPI：由业务模块实现 token / 设备 / 在线会话等认证域清理。
 *
 * <p>未注册实现时由 {@code DefaultLogoutSuccessHandler} 仅返回统一成功响应。</p>
 *
 * @author cyx
 */
public interface SecurityLogoutHandler {

    /**
     * 登出成功后的业务清理与响应
     *
     * @param request        当前请求
     * @param response       当前响应
     * @param authentication 当前认证信息（可能为 null）
     */
    void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication);
}
