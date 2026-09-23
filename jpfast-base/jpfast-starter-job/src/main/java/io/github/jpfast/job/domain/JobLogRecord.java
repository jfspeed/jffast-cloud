package io.github.jpfast.job.domain;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * `sys_job_log` 一行（Starter 视角的轻量模型，由 {@code JobStore#insertLog} 落库）。
 *
 * @author jpfast
 */
@Data
public class JobLogRecord {

    private String jobName;

    private String jobGroup;

    private String invokeTarget;

    /** 执行状态（1成功 2失败） */
    private Integer status;

    private String errorMsg;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    /** 耗时（毫秒） */
    private Long duration;
}
