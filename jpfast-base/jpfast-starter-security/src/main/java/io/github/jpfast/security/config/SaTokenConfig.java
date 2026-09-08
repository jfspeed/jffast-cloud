package io.github.jpfast.security.config;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Sa-Token 拦截器配置。
 * <p>
 * 本类仅负责登录校验；具体接口权限由 Controller 方法上的 {@code @SaCheckPermission}
 * 注解通过 Sa-Token AOP 完成，避免在拦截器里用字符串 contains 做模糊匹配导致权限绕过。
 * <p>
 * 免登录白名单 = 内置基础设施路径 + {@code jpfast.security.auth-excludes} 追加项。
 * 框架不预置业务向的宽泛匿名前缀（如 /oauth2/**、/open/**），由启用对应能力的
 * 应用按需声明，且需自行保证独立鉴权。
 */
@Configuration
@EnableConfigurationProperties(SecurityProperties.class)
public class SaTokenConfig implements WebMvcConfigurer {

    private static final List<String> PUBLIC_PATHS = Arrays.asList(
            "/sys/login", "/sys/getCode", "/sys/phoneLogin", "/sys/sendPhoneCode",
            "/sys/getUserInfo", "/sys/logout"
    );

    private static final List<String> AUTH_WHITELIST = Arrays.asList(
            "/wxback", "/sendMsg", "/getFriendList",
            "/api/favicon.ico", "/upload/**", "/static/**", "/error",
            "/doc.html", "/webjars/**", "/v3/api-docs/swagger-config", "/v3/api-docs/**",
            "/index.html", "/ws/**"
    );

    private final SecurityProperties securityProperties;

    public SaTokenConfig(SecurityProperties securityProperties) {
        this.securityProperties = securityProperties;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handle -> {
            String path = SaHolder.getRequest().getRequestPath();

            if (PUBLIC_PATHS.contains(path)) {
                return;
            }

            StpUtil.checkLogin();
        })).addPathPatterns("/**")
           .excludePathPatterns(excludePaths());
    }

    /** 内置白名单 + 配置追加项合并（追加项在前，便于业务覆盖冲突时优先生效） */
    private List<String> excludePaths() {
        List<String> excludes = new ArrayList<>();
        if (securityProperties.getAuthExcludes() != null) {
            excludes.addAll(securityProperties.getAuthExcludes());
        }
        excludes.addAll(AUTH_WHITELIST);
        return excludes;
    }
}
