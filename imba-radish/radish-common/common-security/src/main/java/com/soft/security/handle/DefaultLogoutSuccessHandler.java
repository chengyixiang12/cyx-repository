package com.soft.security.handle;

import com.soft.common.resultapi.R;
import com.soft.common.utils.ResponseUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;

/**
 * 默认登出成功处理器：业务模块未注册 {@code SecurityLogoutHandler} 时仅返回统一成功响应。
 *
 * @author cyx
 */
public class DefaultLogoutSuccessHandler implements LogoutSuccessHandler {

    @Override
    public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        ResponseUtil.writeMsg(response, HttpStatus.OK.value(), R.ok("注销成功"));
    }
}
