package io.github.jpfast.web.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Web Starter 配置属性
 *
 * <pre>
 * jpfast:
 *   web:
 *     trace-id:
 *       enabled: true        # 是否启用 TraceId（默认 true）
 *     xss:
 *       enabled: true        # 是否启用 XSS 过滤（默认 true）
 *       exclude-urls: []     # XSS 排除的 URL 列表
 * </pre>
 *
 * @author jpfast
 */
@Data
@ConfigurationProperties(prefix = "jpfast.web")
public class WebProperties {

    /** TraceId 链路追踪配置 */
    private TraceId traceId = new TraceId();

    /** XSS 过滤配置 */
    private Xss xss = new Xss();

    /**
     * TraceId 链路追踪配置
     */
    @Data
    public static class TraceId {
        /** 是否启用 TraceId，默认 true */
        private boolean enabled = true;
    }

    /**
     * XSS 过滤配置
     */
    @Data
    public static class Xss {
        /** 是否启用 XSS 过滤，默认 true */
        private boolean enabled = true;
        /** XSS 过滤排除的 URL 列表 */
        private List<String> excludeUrls = new ArrayList<>();
    }
}
