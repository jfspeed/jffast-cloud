package cn.jfspeed.cloud.feign.decoder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Response;
import feign.codec.ErrorDecoder;
import cn.jfspeed.common.core.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Feign 错误解码器：将下游服务返回的 JSON 错误响应转换为 BusinessException。
 * <p>
 * 期望下游服务返回格式：
 * <pre>
 * {
 *   "code": 500,
 *   "msg": "错误信息"
 * }
 * </pre>
 *
 * @author jffast
 */
@Slf4j
public class FeignErrorDecoder implements ErrorDecoder {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Exception decode(String methodKey, Response response) {
        String body = extractBody(response);

        if (body != null) {
            try {
                JsonNode json = objectMapper.readTree(body);
                int code = json.has("code") ? json.get("code").asInt() : response.status();
                String msg = json.has("msg") ? json.get("msg").asText() :
                        json.has("message") ? json.get("message").asText() : "服务调用失败";

                log.warn("Feign 调用失败 [{}]: code={}, msg={}", methodKey, code, msg);
                return new BusinessException(code, msg);
            } catch (Exception e) {
                log.warn("Feign 错误响应解析失败 [{}]: {}", methodKey, body);
            }
        }

        // 无法解析时，返回通用业务异常（code 使用 500，避免与业务状态码冲突）
        String fallbackMsg = "服务调用失败 [" + methodKey + "], HTTP " + response.status();
        log.warn(fallbackMsg);
        return new BusinessException(500, fallbackMsg);
    }

    private String extractBody(Response response) {
        if (response.body() == null) {
            return null;
        }
        try {
            return new String(response.body().asInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.debug("读取 Feign 响应体失败", e);
            return null;
        }
    }
}
