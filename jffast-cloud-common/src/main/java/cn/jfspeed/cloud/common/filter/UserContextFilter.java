package cn.jfspeed.cloud.common.filter;

import cn.jfspeed.cloud.common.context.UserContext;
import cn.jfspeed.cloud.common.util.SignatureUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.regex.Pattern;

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

    private static final Logger log = LoggerFactory.getLogger(UserContextFilter.class);

    /** nonce 在 Redis 中的前缀；所有服务共用同一个 Redis 库，多实例部署时天然共享。 */
    private static final String NONCE_KEY_PREFIX = "jffast:cloud:sign:nonce:";
    /** nonce 只接受 8–64 位字母数字，避免把超长/含分隔符的字符串写成 Redis key。 */
    private static final Pattern NONCE_PATTERN = Pattern.compile("^[0-9A-Za-z-]{8,64}$");

    private final String signSecret;
    private final long toleranceSeconds;
    private final StringRedisTemplate redisTemplate;

    public UserContextFilter(@Value("${jffast.cloud.internal.sign-secret:}") String signSecret,
                             @Value("${jffast.cloud.internal.sign-tolerance-seconds:300}") long toleranceSeconds,
                             StringRedisTemplate redisTemplate) {
        if (signSecret == null || signSecret.isBlank()) {
            throw new IllegalStateException(
                    "jffast.cloud.internal.sign-secret 未配置：请通过环境变量 JFFAST_INTERNAL_SIGN_SECRET "
                            + "提供强随机密钥（例如 openssl rand -hex 32），拒绝以空密钥启动");
        }
        if (toleranceSeconds <= 0 || toleranceSeconds > 3600) {
            throw new IllegalStateException(
                    "jffast.cloud.internal.sign-tolerance-seconds 必须落在 1–3600 秒：当前=" + toleranceSeconds);
        }
        this.signSecret = signSecret;
        this.toleranceSeconds = toleranceSeconds;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        try {
            String userIdHeader = httpRequest.getHeader(SignatureUtil.HEADER_USER_ID);
            String signHeader = httpRequest.getHeader(SignatureUtil.HEADER_USER_SIGN);
            String timestampHeader = httpRequest.getHeader(SignatureUtil.HEADER_USER_TIMESTAMP);
            String nonceHeader = httpRequest.getHeader(SignatureUtil.HEADER_USER_NONCE);
            // 四个头缺任意一个都按匿名处理；下游 Sa-Token 会再次要求登录（fail-closed）
            if (isEmpty(userIdHeader) || isEmpty(signHeader)
                    || isEmpty(timestampHeader) || isEmpty(nonceHeader)) {
                chain.doFilter(request, response);
                return;
            }
            if (!NONCE_PATTERN.matcher(nonceHeader).matches()) {
                log.warn("内部签名 nonce 非法，按匿名处理：uri={}", httpRequest.getRequestURI());
                chain.doFilter(request, response);
                return;
            }
            long timestamp;
            try {
                timestamp = Long.parseLong(timestampHeader);
            } catch (NumberFormatException e) {
                log.warn("内部签名时间戳非法，按匿名处理：uri={}, ts={}", httpRequest.getRequestURI(), timestampHeader);
                chain.doFilter(request, response);
                return;
            }
            long now = Instant.now().getEpochSecond();
            if (Math.abs(now - timestamp) > toleranceSeconds) {
                log.warn("内部签名已过期，按匿名处理：uri={}, ts={}, now={}, tolerance={}s",
                        httpRequest.getRequestURI(), timestamp, now, toleranceSeconds);
                chain.doFilter(request, response);
                return;
            }
            String payload = SignatureUtil.payload(userIdHeader, timestampHeader, nonceHeader);
            if (!SignatureUtil.verify(signSecret, payload, signHeader)) {
                log.warn("内部签名校验失败，按匿名处理：uri={}", httpRequest.getRequestURI());
                chain.doFilter(request, response);
                return;
            }
            // 验签通过后才消费 nonce：同一个 nonce 只能成功一次（重放第二次直接按匿名处理）。
            // Redis 不可用时不能退化成「不校验」——那等于关掉重放保护，故按匿名处理（fail-closed）。
            try {
                Boolean firstUse = redisTemplate.opsForValue().setIfAbsent(
                        NONCE_KEY_PREFIX + nonceHeader, "1", Duration.ofSeconds(toleranceSeconds * 2));
                if (firstUse == null || !firstUse) {
                    log.warn("内部签名 nonce 已被使用（疑似重放），按匿名处理：uri={}, nonce={}",
                            httpRequest.getRequestURI(), nonceHeader);
                    chain.doFilter(request, response);
                    return;
                }
            } catch (RuntimeException e) {
                log.error("nonce 存储不可用，拒绝采信内部签名头（fail-closed）：uri={}", httpRequest.getRequestURI(), e);
                chain.doFilter(request, response);
                return;
            }
            try {
                UserContext.setUserId(Long.valueOf(userIdHeader));
                UserContext.setUserSign(signHeader);
            } catch (NumberFormatException e) {
                // 非法的用户 ID 头，忽略，按匿名处理
            }
            chain.doFilter(request, response);
        } finally {
            UserContext.clear();
        }
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isBlank();
    }
}