package io.github.jpfast.gateway.config;

import com.alibaba.csp.sentinel.adapter.spring.webmvc_v6x.callback.BlockExceptionHandler;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeException;
import com.alibaba.csp.sentinel.slots.block.flow.FlowException;
import com.alibaba.csp.sentinel.slots.block.authority.AuthorityException;
import com.alibaba.csp.sentinel.slots.system.SystemBlockException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Sentinel 配置：注册 URL 级别阻塞处理器，网关被限流/熔断时返回统一 JSON 响应。
 * <p>
 * WebMVC 模式下 Gateway 作为一个 Servlet 应用，Sentinel 的 webmvc adapter 自动拦截请求，
 * 触发流控/熔断时由此 handler 返回 429/503 JSON。
 *
 * @author jpfast
 */
@Configuration
public class SentinelConfig {

    @Resource
    private ObjectMapper objectMapper;

    @Bean
    public BlockExceptionHandler blockExceptionHandler() {
        return this::handleBlock;
    }

    private void handleBlock(HttpServletRequest request, HttpServletResponse response, String blockRequestName, BlockException ex) throws Exception {
        writeBlockResponse(response, ex);
    }

    /**
     * 统一的阻塞响应（429 流控 / 503 熔断 / 403 授权），供两处复用：
     * <ol>
     *   <li>WebMVC 适配器的 {@link BlockExceptionHandler}（服务侧、以及网关自身被 WebMVC 拦截时）；</li>
     *   <li>{@link SentinelGatewayFilter} —— 网关是 **Spring Cloud Gateway MVC（servlet 栈）**，
     *       Sentinel 的 WebMVC 拦截器覆盖不到网关的路由处理链，必须在 Servlet Filter 里直接建 entry。</li>
     * </ol>
     */
    public void writeBlockResponse(HttpServletResponse response, BlockException ex) throws Exception {
        int code;
        String msg;
        if (ex instanceof FlowException) {
            code = 429;
            msg = "网关限流，请求过于频繁，请稍后再试";
        } else if (ex instanceof DegradeException) {
            code = 503;
            msg = "下游服务降级，请稍后重试";
        } else if (ex instanceof AuthorityException) {
            code = 403;
            msg = "无权限访问";
        } else if (ex instanceof SystemBlockException) {
            code = 503;
            msg = "系统保护规则触发，请稍后重试";
        } else {
            code = 429;
            msg = "限流拦截：" + ex.getClass().getSimpleName();
        }
        Map<String, Object> body = new HashMap<>(4);
        body.put("code", code);
        body.put("msg", msg);
        body.put("data", null);
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
