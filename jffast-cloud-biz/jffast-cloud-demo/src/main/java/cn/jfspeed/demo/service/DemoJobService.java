package cn.jfspeed.demo.service;

import cn.jfspeed.job.annotation.JfFastJob;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 本服务的定时任务示例 —— **定时任务属于声明它的服务**。
 *
 * <p>要点：
 * <ol>
 *   <li>任务定义**以注解为主**：`@JfFastJob` 标注的方法就是这个服务对外提供的任务；
 *       服务启动时由 `jffast-starter-job` 的 {@code JobScheduler} 自动登记进 `sys_job`，
 *       `service_name` 自动填成本服务名（`spring.application.name` = `jffast-demo-service`）；</li>
 *   <li>**只有归属服务会执行它**：本服务调度自己的任务，`jffast-system-service` 只执行
 *       `service_name` 为空的任务 —— 不会再出现"同一任务被两个服务各跑一遍"；</li>
 *   <li>**默认暂停**（`@JfFastJob.enabled` 默认 false）：任务的频率与影响面属于运维决策，
 *       需到「系统管理 → 定时任务」显式启用；启用后**无需重启**（调度器每 30 秒对一次库）；</li>
 *   <li>多副本部署时，执行前会抢 Redis 锁（`jffast:job:lock:*`），同一时刻只有一个副本真正执行。</li>
 * </ol>
 *
 * <p>命名沿用 base 示例（`demoJobService`）：`sys_job` 里已有
 * `demoJobService.cleanExpiredData` 这条（归属为空），本服务启动时会按调用目标**认领**它，
 * 于是这条示例任务自动由 demo 服务自己执行。
 *
 * <p><b>租户上下文声明：有意全量（跨租户统一执行）</b>：定时任务由调度线程执行、不经 TenantFilter，
 * 方法体内拿不到租户上下文，因此下方 {@code DELETE FROM sys_job_log} 面向全表（所有租户的日志）。
 * 这是<b>有意全量</b>，不是条件式的「移植后再补声明」，理由：
 * <ol>
 *   <li>清理是平台级运维动作：过期日志按时间维度统一清理，与租户无关；按租户逐个循环处理
 *       反而会漏清理，且无业务意义；</li>
 *   <li>{@code sys_job_log} 是任务执行审计日志表，按 {@code start_time} 过期清理，
 *       不涉及业务数据隔离，全量删除不会造成跨租户业务数据串改；</li>
 *   <li>Cloud 栈当前无租户实现（无 TenantLineInnerInterceptor），此处也不显式设置 TenantContext：
 *       清理任务需要的是全表视角而非某一租户视角，按租户循环与「跨租户统一清理」的意图相悖，
 *       故既不设 TenantContext，也不应回退到按租户过滤。即便将来移植到带租户的栈，
 *       本声明仍保持「有意全量」语义。</li>
 * </ol>
 *
 * @author jffast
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
    @JfFastJob(name = "清理过期数据")
    public void cleanExpiredData() {
        // 有意全量：跨租户统一按时间清理审计日志，不经 TenantFilter、不设 TenantContext（理由见类注释）。
        // sys_job_log 是平台级任务执行日志，按 start_time 过期清理，不涉及业务数据隔离。
        int removed = jdbcTemplate.update(
                "DELETE FROM sys_job_log WHERE start_time < (CURRENT_TIMESTAMP - INTERVAL 30 DAY)");
        log.info("====== 定时任务Demo（jffast-demo-service）：清理 30 天前的任务执行日志，删除 {} 条 ======", removed);
    }

    /**
     * 生成日报（示例任务，**带参**）。
     * <p>带参任务的调用目标是 `bean.method({param})` 形式，其中 `{param}` 是**占位符** ——
     * 需要在「定时任务」页面上填具体参数（如 `demoJobService.generateReport(daily)`）后才会入库执行。
     */
    @JfFastJob(name = "生成日报", params = "reportType")
    public void generateReport(String reportType) {
        log.info("====== 定时任务Demo（jffast-demo-service）：生成 {} 报告完成 ======", reportType);
    }
}
