package io.github.jpfast.security.config;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;
import java.util.List;

/**
 * Sa-Token 拦截器配置。
 * <p>
 * 本类仅负责登录校验；具体接口权限由 Controller 方法上的 {@code @SaCheckPermission}
 * 注解通过 Sa-Token AOP 完成，避免在拦截器里用字符串 contains 做模糊匹配导致权限绕过。
 */
@Configuration
public class SaTokenConfig implements WebMvcConfigurer {

    private static final List<String> PUBLIC_PATHS = Arrays.asList(
            "/sys/login", "/sys/getCode", "/sys/phoneLogin", "/sys/sendPhoneCode",
            "/sys/getUserInfo", "/sys/logout"
    );

    private static final List<String> AUTH_WHITELIST = Arrays.asList(
            "/wxback", "/sendMsg", "/getFriendList",
            "/api/favicon.ico", "/upload/**", "/static/**", "/error",
            "/doc.html", "/webjars/**", "/v3/api-docs/swagger-config", "/v3/api-docs/**",
            "/index.html", "/ws/**",
            "/oauth2/**",
            "/open/**" // 开放接口前缀，由平台扩展拦截器独立鉴权，不参与登录态校验
    );

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handle -> {
            String path = SaHolder.getRequest().getRequestPath();

            if (PUBLIC_PATHS.contains(path)) {
                return;
            }

            StpUtil.checkLogin();
        })).addPathPatterns("/**")
           .excludePathPatterns(AUTH_WHITELIST);
    }
}
