package cn.jfspeed.gateway.handler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;

import tools.jackson.databind.json.JsonMapper;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

/**
 * Gateway 全局异常处理器。
 * <p>
 * 统一将异常转换为标准 JSON 响应格式：
 * <pre>
 * {
 *   "code": 401,
 *   "msg": "未登录或 Token 已过期"
 * }
 * </pre>
 * <p>
 * 注意：Gateway 作为边缘网关，不依赖 jffast-common 的 R 类（避免引入业务依赖），
 * 直接构造 Map 序列化为 JSON。
 *
 * @author jffast
 */
@Slf4j
@Component
public class GatewayExceptionHandler implements HandlerExceptionResolver {

    private static final JsonMapper OBJECT_MAPPER = JsonMapper.builder().build();

    @Override
    public ModelAndView resolveException(HttpServletRequest request,
                                         HttpServletResponse response,
                                         Object handler, Exception ex) {
        int status = HttpStatus.INTERNAL_SERVER_ERROR.value();
        String message = "服务器内部错误";

        // 根据异常类型映射 HTTP 状态码和消息
        if (ex instanceof org.springframework.web.servlet.NoHandlerFoundException) {
            status = HttpStatus.NOT_FOUND.value();
            message = "接口不存在: " + request.getMethod() + " " + request.getRequestURI();
        } else if (ex instanceof org.springframework.web.HttpRequestMethodNotSupportedException) {
            status = HttpStatus.METHOD_NOT_ALLOWED.value();
            message = "请求方法不支持: " + ex.getMessage();
        } else if (ex instanceof org.springframework.web.HttpMediaTypeNotSupportedException) {
            status = HttpStatus.UNSUPPORTED_MEDIA_TYPE.value();
            message = "不支持的媒体类型: " + ex.getMessage();
        } else {
            log.error("Gateway 未捕获异常 [{} {}]: {}",
                    request.getMethod(), request.getRequestURI(), ex.getMessage(), ex);
        }

        writeJsonResponse(response, status, message);
        return new ModelAndView();
    }

    /**
     * 写入 JSON 响应。
     */
    public static void writeJsonResponse(HttpServletResponse response, int status, String message) {
        try {
            response.setStatus(status);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("code", status);
            body.put("msg", message);

            response.getWriter().write(OBJECT_MAPPER.writeValueAsString(body));
        } catch (IOException e) {
            log.error("写入 Gateway 错误响应失败", e);
        }
    }
}
