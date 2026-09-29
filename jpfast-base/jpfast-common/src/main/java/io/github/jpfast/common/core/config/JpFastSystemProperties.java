package io.github.jpfast.common.core.config;

import io.github.jpfast.common.core.base.BaseConstant;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Data;

/**
 * 系统级可配置常量（初始密码等）。
 * <p>
 * 此前初始密码硬编码在 {@link BaseConstant#INIT_PASSWORD}，无法在交付/生产环境覆盖。
 * 现改为配置注入，默认值仍是开箱即用的示例密码：
 *
 * <pre>
 * jpfast:
 *   system:
 *     init-password: ${JPFAST_INIT_PASSWORD:A@123456}
 * </pre>
 *
 * @author jpfast
 */
@Data
@Component
@ConfigurationProperties(prefix = "jpfast.system")
public class JpFastSystemProperties {

    /** 新建/重置用户时使用的初始密码；同时也是「新密码不得与初始密码相同」的比对基准 */
    private String initPassword = BaseConstant.INIT_PASSWORD;
}
