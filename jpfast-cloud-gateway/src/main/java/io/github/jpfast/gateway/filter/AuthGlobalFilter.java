package io.github.jpfast.gateway.filter;

import cn.dev33.satoken.stp.StpUtil;
import io.github.jpfast.cloud.common.util.SignatureUtil;
import io.github.jpfast.gateway.handler.GatewayExceptionHandler;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.core.env.Environment;
import org.springframework.util.AntPathMatcher;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 网关鉴权过滤器。
 * <p>
 * 职责：
 * <ul>
 *   <li>验证 Sa-Token 有效性（白名单路径跳过）</li>
 *   <li>将 X-User-Id 及对应 X-User-Sign（HmacSHA256 签名）注入请求 Header 传递给下游，供下游验签</li>
 *   <li>鉴权失败返回标准 JSON 错误响应</li>
 * </ul>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 100)
public class AuthGlobalFilter implements Filter {

    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_USER_SIGN = "X-User-Sign";

    /**
     * 任何环境都放行的白名单（登录相关）。
     */
    private static final List<String> AUTH_EXCLUDE_COMMON = List.of(
            "/auth/login",
            "/auth/captcha",
            "/auth/register"
    );

    /**
     * 仅开发/测试环境放行的文档与监控端点，生产环境一律要求鉴权，避免信息暴露。
     */
    private static final List<String> AUTH_EXCLUDE_DEV_ONLY = List.of(
            "/doc.html",
            "/webjars/**",
            "/v3/api-docs/**",
            "/actuator/**"
    );

    private final String signSecret;
    private final Environment environment;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public AuthGlobalFilter(@Value("${jpfast.cloud.internal.sign-secret:}") String signSecret,
                            Environment environment) {
        this.signSecret = signSecret;
        this.environment = environment;
    }

    private boolean isExcluded(String path) {
        for (String excludePath : AUTH_EXCLUDE_COMMON) {
            if (pathMatcher.match(excludePath, path)) {
                return true;
            }
        }
        if (!isProduction()) {
            for (String excludePath : AUTH_EXCLUDE_DEV_ONLY) {
                if (pathMatcher.match(excludePath, path)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isProduction() {
        for (String profile : environment.getActiveProfiles()) {
            if ("prod".equals(profile) || "production".equals(profile)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        String path = httpRequest.getRequestURI();

        if (isExcluded(path)) {
            chain.doFilter(request, response);
            return;
        }

        String token = httpRequest.getHeader("token");
        if (token == null || token.isEmpty()) {
            GatewayExceptionHandler.writeJsonResponse(httpResponse,
                    HttpStatus.UNAUTHORIZED.value(), "未登录或 Token 未传递");
            return;
        }

        Object loginId;
        try {
            loginId = StpUtil.getLoginIdByToken(token);
        } catch (Exception e) {
            GatewayExceptionHandler.writeJsonResponse(httpResponse,
                    HttpStatus.UNAUTHORIZED.value(), "Token 无效或已过期");
            return;
        }

        if (loginId == null) {
            GatewayExceptionHandler.writeJsonResponse(httpResponse,
                    HttpStatus.UNAUTHORIZED.value(), "Token 无效或已过期");
            return;
        }

        String userId = loginId.toString();
        String sign = SignatureUtil.sign(signSecret, userId);
        chain.doFilter(new HeaderWrapper(httpRequest, Map.of(
                HEADER_USER_ID, userId,
                HEADER_USER_SIGN, sign
        )), response);
    }

    private static class HeaderWrapper extends HttpServletRequestWrapper {

        private final Map<String, String> extraHeaders;

        HeaderWrapper(HttpServletRequest request, Map<String, String> extraHeaders) {
            super(request);
            this.extraHeaders = extraHeaders;
        }

        @Override
        public String getHeader(String name) {
            if (extraHeaders.containsKey(name)) {
                return extraHeaders.get(name);
            }
            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (extraHeaders.containsKey(name)) {
                return Collections.enumeration(Collections.singletonList(extraHeaders.get(name)));
            }
            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            Map<String, String> all = new HashMap<>();
            Enumeration<String> original = super.getHeaderNames();
            while (original.hasMoreElements()) {
                String name = original.nextElement();
                all.put(name, super.getHeader(name));
            }
            all.putAll(extraHeaders);
            return Collections.enumeration(all.keySet());
        }
    }
}
