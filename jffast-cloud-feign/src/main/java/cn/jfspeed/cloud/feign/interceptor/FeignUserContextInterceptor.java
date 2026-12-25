package cn.jfspeed.cloud.feign.interceptor;

import cn.jfspeed.cloud.common.context.UserContext;
import cn.jfspeed.cloud.common.util.SignatureUtil;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.slf4j.MDC;

import java.time.Instant;
import java.util.UUID;

/**
 * Feign 请求拦截器：自动将当前请求的上下文信息传递到下游服务。
 * <p>
 * 传递内容：
 * <ul>
 *   <li>X-User-Id / X-User-Timestamp / X-User-Nonce / X-User-Sign — 每次调用重新签发，
 *       下游 UserContextFilter 验签、校验时间窗口并消费 nonce</li>
 *   <li>X-Trace-Id — 链路追踪 ID，下游 TraceIdFilter 自动解析</li>
 * </ul>
 * <p>
 * <b>为什么不是直接复制入站签名</b>：入站签名绑定了入站请求的 nonce，下游已经消费过一次；
 * 原样转发会被判为重放。每跳重新生成 nonce + 时间戳 + 签名，才能保证「一次一签」。
 *
 * @author jffast
 */
public class FeignUserContextInterceptor implements RequestInterceptor {

    private static final String HEADER_TRACE_ID = "X-Trace-Id";
    private static final String MDC_TRACE_ID = "traceId";

    private final String signSecret;

    public FeignUserContextInterceptor(String signSecret) {
        this.signSecret = signSecret;
    }

    @Override
    public void apply(RequestTemplate template) {
        Long userId = UserContext.getUserId();
        if (userId != null) {
            String userIdText = String.valueOf(userId);
            String timestamp = String.valueOf(Instant.now().getEpochSecond());
            String nonce = UUID.randomUUID().toString().replace("-", "");
            template.header(SignatureUtil.HEADER_USER_ID, userIdText);
            template.header(SignatureUtil.HEADER_USER_TIMESTAMP, timestamp);
            template.header(SignatureUtil.HEADER_USER_NONCE, nonce);
            template.header(SignatureUtil.HEADER_USER_SIGN,
                    SignatureUtil.sign(signSecret, SignatureUtil.payload(userIdText, timestamp, nonce)));
        }

        // 传递 TraceId，保持链路完整
        String traceId = MDC.get(MDC_TRACE_ID);
        if (traceId != null && !traceId.isEmpty()) {
            template.header(HEADER_TRACE_ID, traceId);
        }
    }
}
