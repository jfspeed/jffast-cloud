package cn.jfspeed.cloud.feign.decoder;

import feign.Response;
import feign.codec.ErrorDecoder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import cn.jfspeed.common.core.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Feign 错误解码器：将下游服务返回的 JSON 错误响应转换为 BusinessException。
 * <p>
 * 期望下游服务返回格式（与通用响应体 {@code R} 一致，消息字段为 {@code message}）：
 * <pre>
 * {
 *   "code": 500,
 *   "message": "错误信息"
 * }
 * </pre>
 * 兼容：老版本若返回 {@code msg} 字段也予以兜底解析。
 *
 * @author jffast
 */
@Slf4j
public class FeignErrorDecoder implements ErrorDecoder {

    /** 错误体读取上限：下游异常响应过大时只取前 64KB，避免全量入堆打满内存 / 日志爆量。 */
    private static final int MAX_ERROR_BODY_BYTES = 64 * 1024;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Exception decode(String methodKey, Response response) {
        String body = extractBody(response);

        if (body != null) {
            try {
                JsonNode json = objectMapper.readTree(body);
                int code = json.has("code") ? json.get("code").asInt() : response.status();
                // R 的字段是 message（非 msg）：以 message 为主，msg 仅作老版本兼容兜底。
                String msg = json.has("message") ? json.get("message").asText() :
                        json.has("msg") ? json.get("msg").asText() : "服务调用失败";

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
        // try-with-resources：asInputStream() 必须关闭，否则连接 / 流句柄泄漏。
        // 用 readNBytes 限制读取量，不再 readAllBytes() 全量入堆（无上限 OOM 风险）。
        try (InputStream in = response.body().asInputStream()) {
            byte[] bytes = in.readNBytes(MAX_ERROR_BODY_BYTES + 1);
            if (bytes.length > MAX_ERROR_BODY_BYTES) {
                // 超限截断：只保留前 64KB，尾部可能被截断导致 JSON 解析失败，
                // 但 decode 会走兜底通用异常，不会把超大响应体读进内存，也不会误抛。
                log.warn("Feign 错误响应体超过 {} 字节，已截断: status={}",
                        MAX_ERROR_BODY_BYTES, response.status());
                bytes = Arrays.copyOf(bytes, MAX_ERROR_BODY_BYTES);
            }
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.debug("读取 Feign 响应体失败", e);
            return null;
        }
    }
}
