package io.github.jpfast.cloud.common.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

/**
 * 链路追踪过滤器。
 * <p>
 * 职责：
 * <ul>
 *   <li>从请求 Header X-Trace-Id 获取 TraceId，若无则自动生成</li>
 *   <li>写入 SLF4J MDC（key = traceId），日志自动携带</li>
 *   <li>将 TraceId 回写到响应 Header，便于客户端关联排查</li>
 *   <li>转发到下游服务（Feign 拦截器应自动传递 X-Trace-Id）</li>
 * </ul>
 * <p>
 * 日志格式建议在 logback-spring.xml 中使用 [%X{traceId}] 占位符。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class TraceIdFilter implements Filter {

    private static final String HEADER_TRACE_ID = "X-Trace-Id";
    private static final String MDC_TRACE_ID = "traceId";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String traceId = httpRequest.getHeader(HEADER_TRACE_ID);
        if (traceId == null || traceId.isBlank()) {
            traceId = generateTraceId();
        }

        MDC.put(MDC_TRACE_ID, traceId);
        httpResponse.setHeader(HEADER_TRACE_ID, traceId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_TRACE_ID);
        }
    }

    private String generateTraceId() {
        // 使用 32 位十六进制 UUID（去掉短横线），与业界主流格式对齐
        return UUID.randomUUID().toString().replace("-", "");
    }
}
