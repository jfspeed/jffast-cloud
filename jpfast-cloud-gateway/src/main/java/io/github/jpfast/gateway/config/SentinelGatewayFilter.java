package io.github.jpfast.gateway.config;

import com.alibaba.csp.sentinel.Entry;
import com.alibaba.csp.sentinel.SphU;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import jakarta.annotation.Resource;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 网关级限流的**真正入口**（修复缺陷 #25：网关侧"配置齐全但不拦"）。
 *
 * <h3>为什么必须在 Servlet Filter 里做</h3>
 * 本网关是 <b>Spring Cloud Gateway MVC</b>（servlet 栈），而 Sentinel 的 WebMVC 适配器
 * （{@code SentinelWebInterceptor}，启动日志里确实有 {@code register SentinelWebInterceptor with urlPatterns: [/**]}）
 * <b>覆盖不到网关自身的路由处理链</b> —— 实测：把 QPS=0（全拦）的规则在网关启动前写进 Nacos
 * 的 {@code jpfast-gateway-flow-rules.json}，{@code /api/sys/getCode} 依旧 200；同一条规则写在
 * **服务侧**（{@code jpfast-system-service-flow-rules.json}）则立即 429。
 *
 * <p>Servlet Filter 在**任何 HandlerMapping 之前**执行，因此这里手工 {@code SphU.entry(...)}
 * 一定覆盖到每一个进网关的请求。资源名沿用交付既有约定 —— <b>请求路径</b>
 * （如 {@code /api/sys/getCode}），与 {@code {app}-flow-rules.json} 里的 resource 一致，
 * 这样现成的规则文件、压测探针（{@code probe-sentinel.ps1}）都无需改动。
 *
 * <p>阻塞响应复用 {@link SentinelConfig#writeBlockResponse}，与 WebMVC 那条路径返回**同一份**
 * 429/503/403 JSON，不会出现"两套错误结构"。
 *
 * <p>注意：Sa-Token 鉴权（{@code AuthGlobalFilter}）在本过滤器之后执行，因此限流对**未登录**
 * 请求同样生效 —— 这正是不希望被刷的接口（验证码、登录）需要的语义。
 *
 * @author jpfast
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@ConditionalOnClass(SphU.class)
public class SentinelGatewayFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(SentinelGatewayFilter.class);

    @Resource
    private SentinelConfig sentinelConfig;

    /**
     * 不作为业务资源参与限流：actuator 健康检查被 docker/K8s 高频调用，
     * 一旦被限流会把实例误判成不健康（进而被摘除），代价远大于收益。
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri == null || uri.startsWith("/actuator") || uri.equals("/error");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String resource = request.getRequestURI();
        Entry entry = null;
        try {
            entry = SphU.entry(resource);
            chain.doFilter(request, response);
        } catch (BlockException ex) {
            log.warn("网关限流命中,resource:{}==>{}", resource, ex.getClass().getSimpleName());
            try {
                sentinelConfig.writeBlockResponse(response, ex);
            } catch (Exception e) {
                // 写响应失败不能再吞掉：否则客户端会拿到一个语义不明的空响应
                throw new IOException("failed to write sentinel block response", e);
            }
        } finally {
            if (entry != null) {
                entry.exit();
            }
        }
    }
}
