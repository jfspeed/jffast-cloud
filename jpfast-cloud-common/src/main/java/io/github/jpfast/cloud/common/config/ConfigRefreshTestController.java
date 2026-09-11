package io.github.jpfast.cloud.common.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 配置刷新测试端点：用于验证配置刷新功能是否正常工作。
 * <p>
 * 使用方式：
 * <ul>
 *     <li>GET /config/demo-value - 获取当前配置值</li>
 * </ul>
 * <p>
 * 测试步骤：
 * <ol>
 *     <li>调用此接口获取当前配置值</li>
 *     <li>在 Nacos 中修改 demo.custom-value 配置项</li>
 *     <li>调用 POST /config/refresh 刷新配置</li>
 *     <li>再次调用此接口，可以看到配置已更新</li>
 * </ol>
 *
 * @author jpfast
 */
@RestController
@RequestMapping("/config")
public class ConfigRefreshTestController {

    private static final Logger log = LoggerFactory.getLogger(ConfigRefreshTestController.class);

    private final DemoConfig demoConfig;

    public ConfigRefreshTestController(DemoConfig demoConfig) {
        this.demoConfig = demoConfig;
    }

    /**
     * 获取当前配置值
     *
     * @return 配置信息
     */
    @GetMapping("/demo-value")
    public Map<String, String> getDemoValue() {
        log.info("[ConfigRefresh] 获取配置值");
        Map<String, String> result = new HashMap<>(2);
        result.put("key", "demo.custom-value");
        result.put("value", demoConfig.getCustomValue());
        return result;
    }
}
