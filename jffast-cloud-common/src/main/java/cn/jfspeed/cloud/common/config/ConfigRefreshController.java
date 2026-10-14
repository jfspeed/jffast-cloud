package cn.jfspeed.cloud.common.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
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
 * 注意：此端点默认<strong>不装配</strong>（fail-closed）。网关没有 {@code /api/config/**}
 * 路由，直连服务端口即可触达，裸奔即未授权刷新 + 变更项探查。只有运维明确在配置中声明
 * {@code jffast.cloud.config.refresh-enabled=true} 时才启用。
 *
 * @author jffast
 */
@RestController
@RequestMapping("/config")
@ConditionalOnProperty(prefix = "jffast.cloud.config", name = "refresh-enabled",
        havingValue = "true", matchIfMissing = false)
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
