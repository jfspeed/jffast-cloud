package io.github.jpfast.demo.service;

import io.github.jpfast.job.annotation.JpFastJob;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 本服务的定时任务示例 —— **定时任务属于声明它的服务**（2026-09-23 缺陷 #50 改造后的参考用法）。
 *
 * <p>要点：
 * <ol>
 *   <li>任务定义**以注解为主**：`@JpFastJob` 标注的方法就是这个服务对外提供的任务；
 *       服务启动时由 `jpfast-starter-job` 的 {@code JobScheduler} 自动登记进 `sys_job`，
 *       `service_name` 自动填成本服务名（`spring.application.name` = `jpfast-demo-service`）；</li>
 *   <li>**只有归属服务会执行它**：本服务调度自己的任务，`jpfast-system-service` 只执行
 *       `service_name` 为空的任务 —— 不会再出现"同一任务被两个服务各跑一遍"；</li>
 *   <li>**默认暂停**（`@JpFastJob.enabled` 默认 false）：任务的频率与影响面属于运维决策，
 *       需到「系统管理 → 定时任务」显式启用；启用后**无需重启**（调度器每 30 秒对一次库）；</li>
 *   <li>多副本部署时，执行前会抢 Redis 锁（`jpfast:job:lock:*`），同一时刻只有一个副本真正执行。</li>
 * </ol>
 *
 * <p>命名沿用 base 示例（`demoJobService`）：`sys_job` 里历史上就有
 * `demoJobService.cleanExpiredData` 这条（归属为空），本服务启动时会按调用目标**认领**它，
 * 于是这条示例任务自动从"由 system 代跑（必然失败）"变成"由 demo 服务自己跑（能跑通）"。
 *
 * @author jpfast
 */
@Slf4j
@Service("demoJobService")
public class DemoJobService {

    @Resource
    private JdbcTemplate jdbcTemplate;

    /**
     * 清理过期的任务执行日志（示例任务，**有真实动作**，方便验证"任务真的跑了"）。
     * <p>删除 `sys_job_log` 中 30 天前的记录 —— 例行运维里很常见的一类清理任务。
     */
    @JpFastJob(name = "清理过期数据")
    public void cleanExpiredData() {
        int removed = jdbcTemplate.update(
                "DELETE FROM sys_job_log WHERE start_time < (CURRENT_TIMESTAMP - INTERVAL 30 DAY)");
        log.info("====== 定时任务Demo（jpfast-demo-service）：清理 30 天前的任务执行日志，删除 {} 条 ======", removed);
    }

    /**
     * 生成日报（示例任务，**带参**）。
     * <p>带参任务的调用目标是 `bean.method({param})` 形式，其中 `{param}` 是**占位符** ——
     * 需要在「定时任务」页面上填具体参数（如 `demoJobService.generateReport(daily)`）后才会入库执行。
     */
    @JpFastJob(name = "生成日报", params = "reportType")
    public void generateReport(String reportType) {
        log.info("====== 定时任务Demo（jpfast-demo-service）：生成 {} 报告完成 ======", reportType);
    }
}
