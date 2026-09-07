package io.github.jpfast.cloud.common.filter;

import io.github.jpfast.cloud.common.context.UserContext;
import io.github.jpfast.cloud.common.util.SignatureUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 下游微服务用户上下文过滤器。
 * <p>
 * 从请求头读取网关签发的 {@code X-User-Id} 与 {@code X-User-Sign}，使用共享密钥验签通过后才写入
 * {@link UserContext}，防止绕过网关直连微服务端口时伪造用户身份。验签失败的请求按匿名处理。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class UserContextFilter implements Filter {

    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_USER_SIGN = "X-User-Sign";

    private final String signSecret;

    public UserContextFilter(@Value("${jpfast.cloud.internal.sign-secret:}") String signSecret) {
        this.signSecret = signSecret;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        try {
            String userIdHeader = httpRequest.getHeader(HEADER_USER_ID);
            String signHeader = httpRequest.getHeader(HEADER_USER_SIGN);
            if (SignatureUtil.verify(signSecret, userIdHeader, signHeader)) {
                try {
                    UserContext.setUserId(Long.valueOf(userIdHeader));
                    UserContext.setUserSign(signHeader);
                } catch (NumberFormatException e) {
                    // 非法的用户 ID 头，忽略，按匿名处理
                }
            }
            chain.doFilter(request, response);
        } finally {
            UserContext.clear();
        }
    }
}