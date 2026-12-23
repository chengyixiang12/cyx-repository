package com.soft.sys.controller;

import com.soft.common.constants.BaseConstant;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.common.constants.RegexConstant;
import com.soft.common.annotation.AccessControl;
import com.soft.common.annotation.SysLock;
import com.soft.sys.core.captcha.SliderCaptchaGenerator;
import com.soft.sys.entity.SysAnnouncement;
import com.soft.sys.entity.SysUser;
import com.soft.sys.model.request.ForgotPasswordDTO;
import com.soft.sys.model.request.LoginDTO;
import com.soft.sys.model.request.RegisterDTO;
import com.soft.sys.model.request.SliderVerifyDTO;
import com.soft.sys.model.vo.LoginAnnouncementVO;
import com.soft.sys.model.vo.LoginVO;
import com.soft.sys.model.vo.SliderCaptchaVO;
import com.soft.sys.properties.RadishProperty;
import com.soft.common.resultapi.R;
import com.soft.sys.service.AuthService;
import com.soft.sys.service.SysAnnouncementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

@RestController
@Tag(name = "鉴权")
@RequestMapping(value = "/auth")
@Slf4j
@Validated
@RequiredArgsConstructor
public class AuthController {

    private final RadishProperty radishProperty;

    private final AuthService authService;

    private final RedisTemplate<String, Object> redisTemplate;

    private final SysAnnouncementService sysAnnouncementService;

    /** 滑块横向误差容忍（像素） */
    private static final int SLIDER_TOLERANCE = 5;

    /** 滑块验证通过标记有效期（秒），登录时一次性消费 */
    private static final int SLIDER_VERIFIED_TTL = 120;

    @PostMapping("/login")
    @Operation(summary = "登录")
    public R<LoginVO> authenticate(@RequestBody @Valid LoginDTO request) {
        if (BaseConstant.LOGIN_METHOD_PASSWORD.equals(request.getLoginMethod())) {
            if (StringUtils.isBlank(request.getUsername())) {
                return R.fail("用户名不能为空");
            }
            if (StringUtils.isBlank(request.getPassword())) {
                return R.fail("密码不能为空");
            }
            if (StringUtils.isBlank(request.getUuid())) {
                return R.fail("唯一标识不能为空");
            }
        } else if (BaseConstant.LOGIN_METHOD_EMAIL.equals(request.getLoginMethod())) {
            if (StringUtils.isBlank(request.getEmail())) {
                return R.fail("邮箱不能为空");
            }
            if (StringUtils.isBlank(request.getEmailCaptcha())) {
                return R.fail("邮箱验证码不能为空");
            }
        } else {
            return R.fail("未知的登录方式");
        }
        if (BaseConstant.LOGIN_METHOD_PASSWORD.equals(request.getLoginMethod())) {
            // 滑块验证通过标记一次性消费：校验通过后写入，登录时读取并删除，防止重放
            String verifiedKey = RedisKeyPrefix.LOGIN_SLIDER_VERIFIED.concat(request.getUuid());
            Boolean verified = redisTemplate.hasKey(verifiedKey);
            redisTemplate.delete(verifiedKey);
            if (!Boolean.TRUE.equals(verified)) {
                return R.fail("请先完成滑块验证");
            }
        } else if (BaseConstant.LOGIN_METHOD_EMAIL.equals(request.getLoginMethod())) {
            Boolean existEmailCaptcha = redisTemplate.hasKey(RedisKeyPrefix.EMAIL_CAPTCHA_KEY.getPrefix() + request.getEmail());
            if (!existEmailCaptcha) {
                return R.fail("邮箱验证码已过期");
            }
        }
        LoginVO loginVo = authService.authenticate(request);
        return R.ok(loginVo);
    }

    @SysLock(name = "user")
    @PostMapping(value = "/register")
    @Operation(summary = "注册")
    public R<Object> register(@RequestBody @Valid RegisterDTO request) {
        if (!Pattern.matches(RegexConstant.USERNAME_PATTERN, request.getUsername())) {
            return R.fail("用户名只能包含英文字母或数字");
        }
        if (!Pattern.matches(RegexConstant.EMAIL, request.getEmail())) {
            return R.fail("非法邮箱");
        }
        // 用户名/邮箱是否重复由唯一索引兜底，冲突时全局异常处理器返回具体提示
        String captchaCache = (String) redisTemplate.opsForValue().get(RedisKeyPrefix.EMAIL_CAPTCHA_KEY.getPrefix() + request.getEmail());
        if (!request.getVerificationCode().equals(captchaCache)) {
            return R.fail("验证码错误，请检查您的邮箱是否更改或者验证码是否过期");
        }
        SysUser sysUser = new SysUser();
        sysUser.setUsername(request.getUsername());
        sysUser.setPassword(request.getPassword());
        sysUser.setNickname(request.getNickname());
        sysUser.setEmail(request.getEmail());
        authService.register(sysUser);
        redisTemplate.delete(RedisKeyPrefix.EMAIL_CAPTCHA_KEY.getPrefix() + request.getEmail());
        return R.ok();
    }

    @PostMapping("/forgotPassword")
    @Operation(summary = "忘记密码-通过邮箱验证码重置密码")
    public R<Object> forgotPassword(@RequestBody @Valid ForgotPasswordDTO request) {
        if (!Pattern.matches(RegexConstant.EMAIL, request.getEmail())) {
            return R.fail("非法邮箱");
        }
        if (request.getVerificationCode().length() != BaseConstant.LOGIN_CAPTCHA_LENGTH) {
            return R.fail("验证码错误");
        }
        authService.forgotPassword(request);
        return R.ok("密码重置成功，请使用新密码登录");
    }

    @GetMapping(value = "/loginAnnouncements")
    @Operation(summary = "获取登录页公告")
    public R<List<LoginAnnouncementVO>> getLoginAnnouncements() {
        // 仅返回已发布（status=1）的公告，按公布时间倒序取最新 5 条
        List<LoginAnnouncementVO> announcements = sysAnnouncementService.lambdaQuery()
                .eq(SysAnnouncement::getStatus, 1)
                .orderByDesc(SysAnnouncement::getPublishTime)
                .last("limit 5")
                .list()
                .stream()
                .map(item -> {
                    LoginAnnouncementVO vo = new LoginAnnouncementVO();
                    vo.setTitle(item.getTitle());
                    vo.setContext(item.getContext());
                    vo.setPublishTime(item.getPublishTime());
                    return vo;
                })
                .toList();
        return R.ok(announcements);
    }

    @GetMapping(value = "/getSliderCaptcha")
    @Operation(summary = "获取滑块验证码")
    @AccessControl(interval = 1, key = "slider-captcha")
    @Parameter(name = "uuid", description = "唯一标识", required = true, in = ParameterIn.QUERY)
    public R<SliderCaptchaVO> getSliderCaptcha(@RequestParam(value = "uuid", required = false) @NotNull(message = "唯一标识不能为空") @Size(min = 15, max = 20, message = "唯一标识范围异常") String uuid) throws IOException {
        SliderCaptchaGenerator.Result result = SliderCaptchaGenerator.generate(radishProperty.getGraphics().getSliderImageDir());

        // 缺口横向坐标只存 Redis，不下发前端；每次刷新同时清掉旧的通过标记
        redisTemplate.opsForValue().set(RedisKeyPrefix.LOGIN_SLIDER_CAPTCHA.concat(uuid),
                result.targetX(), radishProperty.getGraphics().getExpireTime(), TimeUnit.SECONDS);
        redisTemplate.delete(RedisKeyPrefix.LOGIN_SLIDER_VERIFIED.concat(uuid));

        SliderCaptchaVO vo = new SliderCaptchaVO();
        vo.setUuid(uuid);
        vo.setBgImage(result.bgImage());
        vo.setPieceImage(result.pieceImage());
        vo.setPieceY(result.targetY());
        vo.setPiecePadding(result.piecePadding());
        vo.setPieceWidth(result.pieceWidth());
        vo.setPieceHeight(result.pieceHeight());
        vo.setCanvasWidth(result.canvasWidth());
        vo.setCanvasHeight(result.canvasHeight());
        return R.ok(vo);
    }

    @PostMapping(value = "/verifySliderCaptcha")
    @Operation(summary = "校验滑块验证码")
    public R<Object> verifySliderCaptcha(@RequestBody @Valid SliderVerifyDTO request) {
        String key = RedisKeyPrefix.LOGIN_SLIDER_CAPTCHA.concat(request.getUuid());
        Object target = redisTemplate.opsForValue().get(key);
        // 一次性消费：无论成功失败都删除缺口坐标，防止同一张图被反复枚举试探
        redisTemplate.delete(key);
        if (target == null) {
            return R.fail("验证码已过期，请刷新");
        }
        if (!(target instanceof Number targetX)) {
            return R.fail("验证码异常，请刷新");
        }
        if (Math.abs(request.getX() - targetX.intValue()) > SLIDER_TOLERANCE) {
            return R.fail("验证失败，请重试");
        }
        // 写入一次性通过标记，登录时校验并消费
        redisTemplate.opsForValue().set(RedisKeyPrefix.LOGIN_SLIDER_VERIFIED.concat(request.getUuid()),
                "1", SLIDER_VERIFIED_TTL, TimeUnit.SECONDS);
        return R.ok();
    }
}
