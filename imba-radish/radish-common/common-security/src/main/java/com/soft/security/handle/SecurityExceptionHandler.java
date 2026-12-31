package com.soft.security.handle;

import com.soft.common.enums.ResultEnum;
import com.soft.common.resultapi.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AccountExpiredException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 认证 / 授权异常处理器。
 *
 * <p>刻意不放在 {@code radish-common} 的全局异常处理器里：公共库会被网关等未引入
 * spring-security 的模块扫描，携带 Security 异常类型会导致启动 NoClassDefFoundError。
 * 本类由 {@code SecurityAutoConfiguration} 注册，只有引入 common-security 的业务服务才会加载。</p>
 *
 * @author cyx
 */
@Slf4j
@RestControllerAdvice
public class SecurityExceptionHandler {

    /**
     * 权限不足
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<R<Object>> accessDeniedException(AccessDeniedException e) {
        log.warn("权限不足: {}", e.getMessage());
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .contentType(MediaType.APPLICATION_JSON)
                .body(R.fail(ResultEnum.PERMISSION_NOT_ENOUGH));
    }

    /**
     * 账号被锁定
     */
    @ExceptionHandler(LockedException.class)
    public ResponseEntity<R<Object>> handleLockedException(LockedException e) {
        log.warn("账号被锁定: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).contentType(MediaType.APPLICATION_JSON)
                .body(R.fail("账号已被锁定，请联系管理员"));
    }

    /**
     * 账号被禁用
     */
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<R<Object>> handleDisabledException(DisabledException e) {
        log.warn("账号被禁用: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).contentType(MediaType.APPLICATION_JSON)
                .body(R.fail("账号已被禁用"));
    }

    /**
     * 账号已过期
     */
    @ExceptionHandler(AccountExpiredException.class)
    public ResponseEntity<R<Object>> handleAccountExpiredException(AccountExpiredException e) {
        log.warn("账号已过期: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).contentType(MediaType.APPLICATION_JSON)
                .body(R.fail("账号已过期，请联系管理员"));
    }

    /**
     * 凭证已过期
     */
    @ExceptionHandler(CredentialsExpiredException.class)
    public ResponseEntity<R<Object>> handleCredentialsExpiredException(CredentialsExpiredException e) {
        log.warn("凭证已过期: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).contentType(MediaType.APPLICATION_JSON)
                .body(R.fail("凭证已过期，请修改密码"));
    }

    /**
     * 用户名或密码错误
     */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<R<Object>> badCredentialsException(BadCredentialsException e) {
        log.warn("认证失败（用户名或密码错误）");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).contentType(MediaType.APPLICATION_JSON)
                .body(R.fail(StringUtils.hasText(e.getMessage()) ? e.getMessage() : "用户名或密码错误"));
    }
}
