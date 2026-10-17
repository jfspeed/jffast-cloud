package cn.jfspeed.cloud.common.filter;

import cn.jfspeed.cloud.common.context.UserContext;
import cn.jfspeed.cloud.common.util.SignatureUtil;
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
 *
 * @author jffast
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class UserContextFilter implements Filter {

    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_USER_SIGN = "X-User-Sign";

    private final String signSecret;

    public UserContextFilter(@Value("${jffast.cloud.internal.sign-secret:}") String signSecret) {
        if (signSecret == null || signSecret.isBlank()) {
            throw new IllegalStateException(
                    "jffast.cloud.internal.sign-secret 未配置：请通过环境变量 JFFAST_INTERNAL_SIGN_SECRET "
                            + "提供强随机密钥（例如 openssl rand -hex 32），拒绝以空密钥启动");
        }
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