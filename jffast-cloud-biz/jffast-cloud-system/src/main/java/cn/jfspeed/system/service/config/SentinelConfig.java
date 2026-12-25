package cn.jfspeed.system.service.config;

import com.alibaba.csp.sentinel.adapter.spring.webmvc_v6x.callback.BlockExceptionHandler;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeException;
import com.alibaba.csp.sentinel.slots.block.flow.FlowException;
import com.alibaba.csp.sentinel.slots.block.authority.AuthorityException;
import com.alibaba.csp.sentinel.slots.system.SystemBlockException;
import tools.jackson.databind.json.JsonMapper;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Sentinel 配置：注册 URL 级别阻塞处理器，限流/熔断时返回统一 JSON 响应。
 * <p>
 * 方法级限流（@SentinelResource）的回退在注解的 blockHandler 属性中指定，
 * 不在此处统一处理。
 *
 * @author jffast
 */
@Configuration
public class SentinelConfig {

    // Jackson 3（Boot 4 唯一注册的 mapper Bean 即 tools.jackson JsonMapper；
    // 用 com.fasterxml 的 ObjectMapper 会因无同类型 Bean 而启动即 NoSuchBeanDefinitionException）
    @Resource
    private JsonMapper objectMapper;

    /**
     * URL 级别阻塞处理器：当 Sentinel 拦截 HTTP 请求时，返回统一错误结构。
     */
    @Bean
    public BlockExceptionHandler blockExceptionHandler() {
        return this::handleBlock;
    }

    private void handleBlock(HttpServletRequest request, HttpServletResponse response, String blockRequestName, BlockException ex) throws Exception {
        int code;
        String msg;
        if (ex instanceof FlowException) {
            code = 429;
            msg = "请求过于频繁，请稍后再试";
        } else if (ex instanceof DegradeException) {
            code = 503;
            msg = "服务降级，请稍后重试";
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
