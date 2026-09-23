package io.github.jpfast.job.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 定时任务 Starter 配置属性。
 *
 * <pre>
 * jpfast:
 *   job:
 *     enabled: true                 # 整个定时任务能力的总开关（false ⇒ 不注册任何 job Bean，页面接口也不存在）
 *     scheduler:
 *       enabled: true               # 本服务是否调度任务（默认 true）
 *       default-scope: false        # 是否调度「无归属」任务（service_name IS NULL）
 *       refresh-interval-seconds: 30  # 每 N 秒同步一次 sys_job（启停/cron 改动无需重启）；0=关闭
 *     lock:
 *       ttl-seconds: 300            # 执行锁 TTL：防止实例崩溃后锁残留过久（正常执行完会立即释放）
 * </pre>
 *
 * <p><b>归属规则</b>：任务的执行者是 `sys_job.service_name`。注解登记的任务，
 * 其归属自动 = 声明它的服务名（`spring.application.name`）；**只有归属服务会调度它**。
 * 归属为空的（老数据 / 页面手工新建的）由 {@code scheduler.default-scope=true} 的那个服务执行 ——
 * 单体（base/pro）只有一个进程，保持 true 与改造前行为一致；cloud 里只让 `jpfast-system-service` 为 true。
 *
 * @author jpfast
 */
@Data
@ConfigurationProperties(prefix = "jpfast.job")
public class JobProperties {

    /** 是否启用定时任务模块，默认 true（false ⇒ 不装配任何 job Bean，含管理接口） */
    private boolean enabled = true;

    private Scheduler scheduler = new Scheduler();

    private Lock lock = new Lock();

    @Data
    public static class Scheduler {

        /** 本服务是否调度任务（默认 true）。false ⇒ 本服务不调度任何任务（含自己归属的） */
        private boolean enabled = true;

        /**
         * 是否调度「无归属」任务（`service_name IS NULL`）。
         * <p>默认 false：多服务部署里"谁都能跑"正是重复执行的根源；
         * 需要兼容单体 / 历史数据时，由指定的"默认调度者"显式打开。
         */
        private boolean defaultScope = false;

        /** 同步间隔（秒），0 = 不周期同步（启停/cron 改动需重启生效） */
        private int refreshIntervalSeconds = 30;
    }

    @Data
    public static class Lock {

        /** 执行锁 TTL（秒）。任务执行完会主动释放；TTL 只用于兜底"实例崩溃"场景 */
        private long ttlSeconds = 300;
    }
}
