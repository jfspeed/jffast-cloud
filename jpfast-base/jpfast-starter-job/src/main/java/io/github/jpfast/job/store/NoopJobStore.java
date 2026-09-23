package io.github.jpfast.job.store;

import io.github.jpfast.job.domain.JobLogRecord;
import io.github.jpfast.job.domain.JobRecord;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.List;

/**
 * 无数据库（无 {@code JdbcTemplate}）时的空实现：`isAvailable()` 恒为 false，
 * 调度器据此**安静地跳过**登记与调度 —— 让 Starter 可以安全地出现在任何服务里。
 *
 * @author jpfast
 */
@Slf4j
public class NoopJobStore implements JobStore {

    public NoopJobStore() {
        log.info("【定时任务】未检测到数据库（JdbcTemplate），定时任务登记与调度已跳过");
    }

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public List<JobRecord> listAll() {
        return Collections.emptyList();
    }

    @Override
    public JobRecord findByInvokeTarget(String invokeTarget) {
        return null;
    }

    @Override
    public void insert(JobRecord record) {
        // no-op
    }

    @Override
    public void claim(Long id, String serviceName) {
        // no-op
    }

    @Override
    public void insertLog(JobLogRecord record) {
        // no-op
    }
}
