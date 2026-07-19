package io.github.jpfast.job.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Data;

/**
 * 定时任务 Starter 配置属性
 *
 * <pre>
 * jpfast:
 *   job:
 *     enabled: true   # 是否启用定时任务模块（默认 true）
 * </pre>
 *
 * @author jpfast
 */
@Data
@ConfigurationProperties(prefix = "jpfast.job")
public class JobProperties {

    /** 是否启用定时任务模块，默认 true */
    private boolean enabled = true;
}
