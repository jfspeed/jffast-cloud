package io.github.jpfast.cloud.feign.interceptor;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import io.github.jpfast.cloud.common.context.UserContext;
import org.slf4j.MDC;

/**
 * Feign 请求拦截器：自动将当前请求的上下文信息传递到下游服务。
 * <p>
 * 传递内容：
 * <ul>
 *   <li>X-User-Id / X-User-Name — 用户身份，下游 UserContextFilter 自动解析</li>
 *   <li>X-Trace-Id — 链路追踪 ID，下游 TraceIdFilter 自动解析</li>
 * </ul>
 */
public class FeignUserContextInterceptor implements RequestInterceptor {

    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_USER_NAME = "X-User-Name";
    private static final String HEADER_TRACE_ID = "X-Trace-Id";
    private static final String MDC_TRACE_ID = "traceId";

    @Override
    public void apply(RequestTemplate template) {
        Long userId = UserContext.getUserId();
        if (userId != null) {
            template.header(HEADER_USER_ID, String.valueOf(userId));
        }

        String userName = UserContext.getUserName();
        if (userName != null) {
            template.header(HEADER_USER_NAME, userName);
        }

        // 传递 TraceId，保持链路完整
        String traceId = MDC.get(MDC_TRACE_ID);
        if (traceId != null && !traceId.isEmpty()) {
            template.header(HEADER_TRACE_ID, traceId);
        }
    }
}
