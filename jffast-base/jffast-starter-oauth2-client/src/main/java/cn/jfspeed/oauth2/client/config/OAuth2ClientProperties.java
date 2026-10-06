package cn.jfspeed.oauth2.client.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * OAuth2 Client Starter 配置属性（仅开关；第三方接入配置存数据库 sys_oauth2_client_config 表，走页面维护）。
 *
 * @author jffast
 */
@Data
@ConfigurationProperties(prefix = "jffast.oauth2.client")
public class OAuth2ClientProperties {

    /** 是否启用本 Starter，默认 false */
    private boolean enabled = false;

    /** 是否暴露调试令牌接口 /oauth2/client/token/{provider}，默认 false */
    private boolean exposeToken = false;
}
