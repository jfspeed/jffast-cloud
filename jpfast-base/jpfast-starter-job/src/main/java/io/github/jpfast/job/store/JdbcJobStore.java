package io.github.jpfast.job.store;

import cn.hutool.core.util.IdUtil;
import io.github.jpfast.job.domain.JobLogRecord;
import io.github.jpfast.job.domain.JobRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

/**
 * `sys_job` / `sys_job_log` 的 JdbcTemplate 实现。
 *
 * <p>设计要点：
 * <ul>
 *   <li><b>不依赖 `jpfast-system`</b>：这样任何服务引入本 Starter 就拥有"登记 + 调度自己的任务"的能力
 *       （缺陷 #50 的根因就是"调度能力被焊在 system 模块里"，导致 cloud 的 demo 服务无法承载自己的任务）；</li>
 *   <li><b>SQL 保持跨库可移植</b>：不写 `NOW()`/`SYSDATE` 之类函数，时间列交给 Java 传参或数据库默认值，
 *       以便 MySQL/PostgreSQL/Oracle/达梦/人大金仓 都能跑（项目支持多数据库）；</li>
 *   <li><b>缺表/缺列时"降级不崩"</b>：存量库还没执行 `sql/sys_job_alter.sql`（没有 `service_name` 列）时，
 *       读一次就报错 → 打一条**可操作的**错误日志并把本 Store 置为不可用，
 *       服务照常启动（否则客户升级后会直接起不来，违背"可平滑升级"）。</li>
 * </ul>
 *
 * @author jpfast
 */
@Slf4j
public class JdbcJobStore implements JobStore {

    private static final String COLS = "id, job_name, job_group, invoke_target, cron_expression, "
            + "misfire_policy, concurrent, status, service_name, remark";

    private final JdbcTemplate jdbcTemplate;

    /** 一旦发现表/列缺失就置 false，并停止后续查询（避免刷屏） */
    private volatile boolean available = true;

    public JdbcJobStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    @Override
    public List<JobRecord> listAll() {
        if (!available) {
            return Collections.emptyList();
        }
        try {
            return jdbcTemplate.query("SELECT " + COLS + " FROM sys_job", this::mapRow);
        } catch (DataAccessException e) {
            degrade(e);
            return Collections.emptyList();
        }
    }

    @Override
    public JobRecord findByInvokeTarget(String invokeTarget) {
        if (!available) {
            return null;
        }
        try {
            List<JobRecord> list = jdbcTemplate.query(
                    "SELECT " + COLS + " FROM sys_job WHERE invoke_target = ? ORDER BY id", this::mapRow, invokeTarget);
            return list.isEmpty() ? null : list.get(0);
        } catch (DataAccessException e) {
            degrade(e);
            return null;
        }
    }

    @Override
    public void insert(JobRecord record) {
        if (!available) {
            return;
        }
        try {
            jdbcTemplate.update("INSERT INTO sys_job (id, job_name, job_group, invoke_target, cron_expression, "
                            + "misfire_policy, concurrent, status, service_name, remark) VALUES (?,?,?,?,?,?,?,?,?,?)",
                    IdUtil.getSnowflakeNextId(),
                    record.getJobName(),
                    record.getJobGroup(),
                    record.getInvokeTarget(),
                    record.getCronExpression() == null ? "" : record.getCronExpression(),
                    record.getMisfirePolicy() == null ? "3" : record.getMisfirePolicy(),
                    record.getConcurrent() == null ? 0 : record.getConcurrent(),
                    record.getStatus() == null ? 0 : record.getStatus(),
                    record.getServiceName(),
                    record.getRemark());
        } catch (DataAccessException e) {
            degrade(e);
        }
    }

    @Override
    public void claim(Long id, String serviceName) {
        if (!available) {
            return;
        }
        try {
            jdbcTemplate.update("UPDATE sys_job SET service_name = ? WHERE id = ? AND service_name IS NULL",
                    serviceName, id);
        } catch (DataAccessException e) {
            degrade(e);
        }
    }

    @Override
    public void insertLog(JobLogRecord record) {
        if (!available) {
            return;
        }
        try {
            jdbcTemplate.update("INSERT INTO sys_job_log (id, job_name, job_group, invoke_target, status, "
                            + "error_msg, start_time, end_time, duration) VALUES (?,?,?,?,?,?,?,?,?)",
                    IdUtil.getSnowflakeNextId(),
                    record.getJobName(),
                    record.getJobGroup(),
                    record.getInvokeTarget(),
                    record.getStatus(),
                    record.getErrorMsg(),
                    record.getStartTime(),
                    record.getEndTime(),
                    record.getDuration());
        } catch (DataAccessException e) {
            // 记日志失败不应影响任务本身的执行结果
            degrade(e);
        }
    }

    private JobRecord mapRow(ResultSet rs, int rowNum) throws SQLException {
        JobRecord r = new JobRecord();
        r.setId(rs.getLong("id"));
        r.setJobName(rs.getString("job_name"));
        r.setJobGroup(rs.getString("job_group"));
        r.setInvokeTarget(rs.getString("invoke_target"));
        r.setCronExpression(rs.getString("cron_expression"));
        r.setMisfirePolicy(rs.getString("misfire_policy"));
        r.setConcurrent(rs.getInt("concurrent"));
        r.setStatus(rs.getInt("status"));
        r.setServiceName(rs.getString("service_name"));
        r.setRemark(rs.getString("remark"));
        return r;
    }

    private void degrade(DataAccessException e) {
        if (available) {
            available = false;
            log.error("【定时任务】读写 sys_job 失败，本服务的定时任务已降级（不影响服务启动与其它功能）。"
                    + "若是存量库升级，请先执行 sql/sys_job_alter.sql（补 sys_job.service_name 列）。原因: {}",
                    e.getMessage());
        } else {
            log.debug("【定时任务】sys_job 不可用，跳过：{}", e.getMessage());
        }
    }
}
