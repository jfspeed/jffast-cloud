package io.github.jpfast.gateway.filter;

import cn.dev33.satoken.stp.StpUtil;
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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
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
 *   <li>将 X-User-Id 注入请求 Header 传递给下游</li>
 *   <li>鉴权失败返回标准 JSON 错误响应</li>
 * </ul>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 100)
public class AuthGlobalFilter implements Filter {

    private static final List<String> EXCLUDE_PATHS = List.of(
            "/auth/login",
            "/auth/captcha",
            "/auth/register",
            "/doc.html",
            "/webjars/**",
            "/v3/api-docs/**",
            "/actuator/**"
    );

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        String path = httpRequest.getRequestURI();

        for (String excludePath : EXCLUDE_PATHS) {
            if (pathMatcher.match(excludePath, path)) {
                chain.doFilter(request, response);
                return;
            }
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

        chain.doFilter(new HeaderWrapper(httpRequest, Map.of(
                "X-User-Id", loginId.toString()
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
