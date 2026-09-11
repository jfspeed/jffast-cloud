package io.github.jpfast.cloud.common.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.context.environment.EnvironmentChangeEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 配置刷新监听器：监听 Nacos 配置变更事件，记录配置刷新日志。
 * <p>
 * 使用方式：依赖 jpfast-cloud-common 的微服务自动生效。
 * <p>
 * 功能：
 * <ul>
 *     <li>监听 EnvironmentChangeEvent，记录哪些配置项发生了变更</li>
 *     <li>提供配置刷新日志，便于排查问题</li>
 * </ul>
 *
 * @author jpfast
 */
@Component
public class ConfigRefreshListener {

    private static final Logger log = LoggerFactory.getLogger(ConfigRefreshListener.class);

    /**
     * 监听配置变更事件
     *
     * @param event 配置变更事件
     */
    @EventListener
    public void onEnvironmentChange(EnvironmentChangeEvent event) {
        Set<String> changedKeys = event.getKeys();
        if (changedKeys.isEmpty()) {
            log.info("[ConfigRefresh] 配置刷新完成，无变更项");
        } else {
            log.info("[ConfigRefresh] 配置刷新完成，变更项: {}", changedKeys);
        }
    }
}
