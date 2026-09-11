package io.github.jpfast.social.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

/**
 * 社交登录 Starter 配置属性
 *
 * <pre>
 * jpfast:
 *   social:
 *     enabled: false           # 是否启用社交登录（默认 false）
 *     providers:
 *       github:
 *         client-id: xxx
 *         client-secret: xxx
 *         redirect-uri: http://localhost:7200/social/callback/github
 *       gitee:
 *         client-id: xxx
 *         client-secret: xxx
 *         redirect-uri: http://localhost:7200/social/callback/gitee
 * </pre>
 *
 * @author jpfast
 */
@Data
@ConfigurationProperties(prefix = "jpfast.social")
public class SocialProperties {

    /** 是否启用社交登录，默认 false */
    private boolean enabled = false;

    /** 第三方平台配置，key 为平台名称（如 github/gitee） */
    private Map<String, ProviderConfig> providers = new HashMap<>();

    /**
     * 第三方平台配置
     */
    @Data
    public static class ProviderConfig {
        /** 客户端 ID */
        private String clientId;
        /** 客户端密钥 */
        private String clientSecret;
        /** 回调地址 */
        private String redirectUri;
        /** 授权地址（可选，使用平台默认地址） */
        private String authorizationUrl;
        /** Token 地址（可选，使用平台默认地址） */
        private String tokenUrl;
        /** 用户信息地址（可选，使用平台默认地址） */
        private String userInfoUrl;
        /** 授权范围 */
        private String scope;
        /** 额外参数，用于 URL 模板占位符替换（如 microsoft 的 tenant_id） */
        private Map<String, String> extra;
    }
}
