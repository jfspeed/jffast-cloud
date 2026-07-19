package io.github.jpfast.common.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Data;

/**
 * RSA 密钥配置属性
 * <p>
 * 用于前端密码加密传输，客户端使用公钥加密，服务端使用私钥解密。
 * </p>
 *
 * <pre>
 * jpfast:
 *   rsa:
 *     privateKey: MIIBojANBgkqh...
 *     publicKey: MIIBIjANBgkqh...
 * </pre>
 *
 * @author jpfast
 */
@Data
@Component
@ConfigurationProperties(prefix = "jpfast.rsa")
public class JpFastProperties {

    /** RSA 私钥（服务端解密用，必填） */
    private String privateKey;

    /** RSA 公钥（下发给前端加密用，必填） */
    private String publicKey;
}
