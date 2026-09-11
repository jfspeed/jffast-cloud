package io.github.jpfast.cloud.common.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.context.refresh.ContextRefresher;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/**
 * 配置刷新端点：提供手动刷新配置的能力。
 * <p>
 * 使用方式：
 * <ul>
 *     <li>POST /config/refresh - 刷新配置并返回变更项</li>
 * </ul>
 * <p>
 * 注意：此端点应在生产环境中限制访问权限，或通过网关白名单控制。
 *
 * @author jpfast
 */
@RestController
@RequestMapping("/config")
public class ConfigRefreshController {

    private static final Logger log = LoggerFactory.getLogger(ConfigRefreshController.class);

    private final ContextRefresher contextRefresher;

    public ConfigRefreshController(ContextRefresher contextRefresher) {
        this.contextRefresher = contextRefresher;
    }

    /**
     * 手动刷新配置
     *
     * @return 变更的配置项
     */
    @PostMapping("/refresh")
    public Set<String> refresh() {
        log.info("[ConfigRefresh] 手动触发配置刷新");
        Set<String> changedKeys = contextRefresher.refresh();
        log.info("[ConfigRefresh] 配置刷新完成，变更项: {}", changedKeys);
        return changedKeys;
    }
}
