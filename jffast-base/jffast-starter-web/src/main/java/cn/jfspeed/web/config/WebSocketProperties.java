package cn.jfspeed.web.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * WebSocket 配置属性
 *
 * @author jffast
 */
@Data
@ConfigurationProperties(prefix = "jffast.websocket")
public class WebSocketProperties {

    /** 是否启用 WebSocket */
    private boolean enabled = true;

    /** WebSocket 路径 */
    private String path = "/ws";

    /** 允许的来源（逗号分隔，空表示允许所有） */
    private String allowedOrigins = "";
}
