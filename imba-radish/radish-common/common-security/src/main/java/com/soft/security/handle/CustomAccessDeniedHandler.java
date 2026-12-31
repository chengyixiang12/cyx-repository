package com.soft.security.handle;

import com.soft.common.enums.ResultEnum;
import com.soft.common.resultapi.R;
import com.soft.common.utils.ResponseUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

/**
 * 授权失败（权限不足）处理器
 *
 * @author cyx
 */
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException) {
        ResponseUtil.writeMsg(response, HttpStatus.FORBIDDEN.value(), R.fail(ResultEnum.PERMISSION_NOT_ENOUGH));
    }
}
