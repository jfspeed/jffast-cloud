package io.github.jpfast.system.handler;

import cn.hutool.core.util.StrUtil;
import io.github.jpfast.job.handler.AbstractQuartzJob;
import io.github.jpfast.job.util.JobInvokeUtil;
import io.github.jpfast.job.util.SpringContextHolder;
import io.github.jpfast.system.entity.SysJobLog;
import io.github.jpfast.system.service.SysJobLogService;
import org.quartz.JobExecutionContext;

import java.time.Duration;
import java.time.LocalDateTime;

public class QuartzJobExecution extends AbstractQuartzJob {

    @Override
    protected void doExecute(JobExecutionContext context) throws Exception {
        String invokeTarget = context.getJobDetail().getJobDataMap().getString("invokeTarget");
        if (StrUtil.isBlank(invokeTarget)) {
            throw new IllegalArgumentException("调用目标(invokeTarget)不能为空");
        }
        JobInvokeUtil.invokeMethod(invokeTarget);
    }

    @Override
    protected void after(JobExecutionContext context, LocalDateTime startTime, Exception exception) {
        LocalDateTime endTime = LocalDateTime.now();
        SysJobLog jobLog = new SysJobLog();
        jobLog.setJobName(context.getJobDetail().getKey().getName());
        jobLog.setJobGroup(context.getJobDetail().getKey().getGroup());
        jobLog.setInvokeTarget(context.getJobDetail().getJobDataMap().getString("invokeTarget"));
        jobLog.setStartTime(startTime);
        jobLog.setEndTime(endTime);
        jobLog.setDuration(Duration.between(startTime, endTime).toMillis());

        if (exception != null) {
            jobLog.setStatus(2);
            jobLog.setErrorMsg(StrUtil.sub(exception.getMessage(), 0, 2000));
        } else {
            jobLog.setStatus(1);
        }

        try {
            SysJobLogService logService = SpringContextHolder.getBean(SysJobLogService.class);
            logService.save(jobLog);
        } catch (Exception e) {
            log.error("记录任务执行日志失败", e);
        }
    }
}
