package io.github.jpfast.job.store;

import io.github.jpfast.job.domain.JobLogRecord;
import io.github.jpfast.job.domain.JobRecord;

import java.util.List;

/**
 * 定时任务的持久化入口（`sys_job` / `sys_job_log`）。
 *
 * <p>刻意做成接口：默认实现 {@link JdbcJobStore} 用 JdbcTemplate 直连两张表，
 * 因此 **Starter 不需要依赖 `jpfast-system`**；将来若要换成 MyBatis-Plus 或别的存储，
 * 只要提供一个同接口实现并标 {@code @Primary} 即可。
 *
 * @author jpfast
 */
public interface JobStore {

    /** 存储是否可用（无 DataSource、或表/列缺失时为 false —— 此时定时任务静默降级，不影响服务启动） */
    boolean isAvailable();

    /** 全部任务（`sys_job` 全表；调度与归属判定都在内存里做，表通常只有几十行） */
    List<JobRecord> listAll();

    /** 按调用目标查任务（用于注解登记：判断"这个 Bean 方法是否已登记过"） */
    JobRecord findByInvokeTarget(String invokeTarget);

    /** 插入一行任务（id 由实现生成；`create_time` 等交给数据库默认值） */
    void insert(JobRecord record);

    /**
     * 认领：把 `service_name` 为空的任务归属到指定服务。
     * <p>用于老数据平滑迁移 —— 某个服务的代码里存在该任务的 Bean，就由它接手执行。
     */
    void claim(Long id, String serviceName);

    /** 写一条执行日志 */
    void insertLog(JobLogRecord record);
}
