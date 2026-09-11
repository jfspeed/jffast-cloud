package io.github.jpfast.cloud.common.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

/**
 * 示例配置 Bean：演示 @RefreshScope 注解的使用方式。
 * <p>
 * 使用方式：
 * <ul>
 *     <li>在 Nacos 中修改 demo.custom-value 配置项</li>
 *     <li>调用 /config/refresh 或等待自动刷新</li>
 *     <li>再次调用 /config/demo-value 接口，可以看到配置已更新</li>
 * </ul>
 *
 * @author jpfast
 */
@Component
@RefreshScope
public class DemoConfig {

    private static final Logger log = LoggerFactory.getLogger(DemoConfig.class);

    @Value("${demo.custom-value:默认值}")
    private String customValue;

    /**
     * 获取自定义配置值
     *
     * @return 配置值
     */
    public String getCustomValue() {
        log.debug("[DemoConfig] 获取配置值: {}", customValue);
        return customValue;
    }
}
