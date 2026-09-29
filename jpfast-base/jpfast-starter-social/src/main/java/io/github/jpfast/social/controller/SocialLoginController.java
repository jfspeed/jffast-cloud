package io.github.jpfast.social.controller;

import io.github.jpfast.common.web.domain.dto.R;
import io.github.jpfast.log.annotation.SLog;
import io.github.jpfast.security.annotation.RateLimit;
import io.github.jpfast.social.domain.SocialBind;
import io.github.jpfast.social.domain.SocialLoginResult;
import io.github.jpfast.social.domain.SocialUser;
import io.github.jpfast.social.service.SocialLoginService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "社交登录")
@RestController
@RequestMapping("/social")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "jpfast.social.enabled", havingValue = "true")
// 社交登录端点：authorize / callback 是登录前的匿名跳转，bind / unbind / listBinds 是
// 个人维度的绑定管理（仅需登录态、不设权限码）—— 故整类不加 {@code @SaCheckPermission}
// （白名单与理由见 jpfast-boot 的 EndpointPermissionAnnotationTest）。
public class SocialLoginController {

    private final SocialLoginService socialLoginService;

    @GetMapping("/authorize")
    @Operation(summary = "获取授权链接", description = "返回社交平台的 OAuth2 授权链接，前端跳转此链接进行授权")
    public R<String> authorize(@RequestParam String provider,
                               @RequestParam(required = false) String targetUri) {
        return R.success(socialLoginService.getAuthorizationUrl(provider, targetUri));
    }

    @GetMapping("/callback")
    @Operation(summary = "授权回调", description = "社交平台授权后回调，通过 state 解码获取平台标识，换取 access_token 并获取用户信息")
    public R<SocialLoginResult> callback(@RequestParam String code, @RequestParam String state) {
        return R.success(socialLoginService.callback(code, state));
    }

    @PostMapping("/bind")
    @Operation(summary = "绑定社交账号", description = "将社交账号绑定到当前登录用户")
    @SLog(title = "社交账号-绑定")
    @RateLimit(value = "default")
    public R<Void> bind(@RequestBody SocialUser socialUser) {
        socialLoginService.bind(socialUser);
        return R.success();
    }

    @DeleteMapping("/unbind/{provider}")
    @Operation(summary = "解绑社交账号", description = "解除当前用户与指定平台社交账号的绑定")
    @SLog(title = "社交账号-解绑")
    public R<Void> unbind(@PathVariable String provider) {
        socialLoginService.unbind(provider);
        return R.success();
    }

    @GetMapping("/binds")
    @Operation(summary = "查询已绑定社交账号", description = "获取当前登录用户已绑定的所有社交账号列表")
    public R<List<SocialBind>> listBinds() {
        return R.success(socialLoginService.listBinds());
    }
}
