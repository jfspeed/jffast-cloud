package io.github.jpfast.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.github.jpfast.common.data.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_job")
public class SysJob extends BaseEntity {

    @TableField("job_name")
    private String jobName;

    @TableField("job_group")
    private String jobGroup;

    @TableField("invoke_target")
    private String invokeTarget;

    @TableField("cron_expression")
    private String cronExpression;

    @TableField("misfire_policy")
    private String misfirePolicy;

    @TableField("concurrent")
    private Integer concurrent;

    @TableField("status")
    private Integer status;

    /**
     * **执行该任务的服务名**（`spring.application.name`）。
     * <p>注解（`@JpFastJob`）登记的任务由声明它的服务自动填本服务名；
     * 为空表示"无归属"—— 由 `jpfast.job.scheduler.default-scope=true` 的默认调度者执行
     * （单体即唯一进程；cloud 里通常是 `jpfast-system-service`）。
     * <p>见缺陷 #50：改造前没有这个字段，导致 cloud 里 system 与 flow 把每个任务各跑一遍。
     */
    @TableField("service_name")
    private String serviceName;

    @TableField("remark")
    private String remark;
}
