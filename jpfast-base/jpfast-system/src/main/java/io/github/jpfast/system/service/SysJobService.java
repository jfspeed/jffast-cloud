package io.github.jpfast.system.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.github.jpfast.common.data.base.BaseService;
import io.github.jpfast.common.core.util.page.PageReq;
import io.github.jpfast.common.core.util.page.PageRes;
import io.github.jpfast.common.data.util.page.PageUtil;
import io.github.jpfast.job.manager.QuartzManager;
import io.github.jpfast.job.util.CronUtil;
import io.github.jpfast.system.domain.dto.SysJobQueryRequest;
import io.github.jpfast.system.entity.SysJob;
import io.github.jpfast.system.entity.SysJobLog;
import io.github.jpfast.system.handler.QuartzJobExecution;
import io.github.jpfast.system.mapper.SysJobMapper;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SysJobService extends BaseService<SysJobMapper, SysJob> {

    private static final Logger log = LoggerFactory.getLogger(SysJobService.class);

    @Resource
    private QuartzManager quartzManager;

    @Resource
    private SysJobLogService sysJobLogService;

    public void init() {
        List<SysJob> jobs = list(new LambdaQueryWrapper<SysJob>().eq(SysJob::getStatus, 1));
        for (SysJob job : jobs) {
            try {
                quartzManager.createJob(job.getJobName(), job.getJobGroup(),
                        job.getCronExpression(), QuartzJobExecution.class, buildJobDataMap(job));
            } catch (Exception e) {
                log.error("初始化定时任务失败: {}", job.getJobName(), e);
            }
        }
    }

    public PageRes<SysJob> page(SysJobQueryRequest query, PageReq pageReq) {
        LambdaQueryWrapper<SysJob> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StrUtil.isNotBlank(query.getJobName()), SysJob::getJobName, query.getJobName());
        queryWrapper.eq(StrUtil.isNotBlank(query.getJobGroup()), SysJob::getJobGroup, query.getJobGroup());
        queryWrapper.eq(query.getStatus() != null, SysJob::getStatus, query.getStatus());
        queryWrapper.orderByDesc(SysJob::getCreateTime);
        return PageUtil.resultPageMp(baseMapper.selectPage(pageReq.getPage(), queryWrapper));
    }

    public void createJob(SysJob job) {
        CronUtil.validate(job.getCronExpression());
        save(job);
        if (job.getStatus() != null && job.getStatus() == 1) {
            scheduleJob(job);
        }
    }

    public void updateJob(SysJob job) {
        CronUtil.validate(job.getCronExpression());
        SysJob oldJob = getById(job.getId());
        if (oldJob != null) {
            try {
                quartzManager.deleteJob(oldJob.getJobName(), oldJob.getJobGroup());
            } catch (Exception e) {
                log.error("删除旧定时任务失败: {}", oldJob.getJobName(), e);
            }
        }
        updateById(job);
        if (job.getStatus() != null && job.getStatus() == 1) {
            scheduleJob(job);
        }
    }

    public void deleteJob(Long id) {
        SysJob job = getById(id);
        if (job != null) {
            try {
                quartzManager.deleteJob(job.getJobName(), job.getJobGroup());
            } catch (Exception e) {
                log.error("删除定时任务失败: {}", job.getJobName(), e);
            }
            removeById(id);
        }
    }

    public void pauseJob(Long id) {
        SysJob job = getById(id);
        if (job != null) {
            try {
                quartzManager.pauseJob(job.getJobName(), job.getJobGroup());
                job.setStatus(0);
                updateById(job);
            } catch (Exception e) {
                log.error("暂停定时任务失败: {}", job.getJobName(), e);
                throw new RuntimeException("暂停定时任务失败: " + e.getMessage());
            }
        }
    }

    public void resumeJob(Long id) {
        SysJob job = getById(id);
        if (job != null) {
            try {
                quartzManager.resumeJob(job.getJobName(), job.getJobGroup());
                job.setStatus(1);
                updateById(job);
            } catch (Exception e) {
                log.error("恢复定时任务失败: {}", job.getJobName(), e);
                throw new RuntimeException("恢复定时任务失败: " + e.getMessage());
            }
        }
    }

    public void triggerJob(Long id) {
        SysJob job = getById(id);
        if (job != null) {
            try {
                quartzManager.triggerJob(job.getJobName(), job.getJobGroup());
            } catch (Exception e) {
                log.error("立即执行定时任务失败: {}", job.getJobName(), e);
                throw new RuntimeException("立即执行定时任务失败: " + e.getMessage());
            }
        }
    }

    public boolean checkCron(String cronExpression) {
        return CronUtil.isValid(cronExpression);
    }

    public String getNextExecution(String cronExpression) {
        java.util.Date next = CronUtil.getNextExecution(cronExpression);
        return next != null ? next.toString() : null;
    }

    private void scheduleJob(SysJob job) {
        try {
            quartzManager.createJob(job.getJobName(), job.getJobGroup(),
                    job.getCronExpression(), QuartzJobExecution.class, buildJobDataMap(job));
        } catch (Exception e) {
            log.error("调度定时任务失败: {}", job.getJobName(), e);
            throw new RuntimeException("调度定时任务失败: " + e.getMessage());
        }
    }

    private Map<String, Object> buildJobDataMap(SysJob job) {
        Map<String, Object> params = new HashMap<>();
        params.put("invokeTarget", job.getInvokeTarget());
        params.put("misfirePolicy", job.getMisfirePolicy());
        params.put("concurrent", job.getConcurrent());
        return params;
    }

    /**
     * 分页查询任务执行日志
     */
    public PageRes<SysJobLog> pageJobLog(Long jobId, Integer pageNo, Integer pageSize) {
        LambdaQueryWrapper<SysJobLog> queryWrapper = new LambdaQueryWrapper<>();
        if (jobId != null) {
            SysJob job = getById(jobId);
            if (job != null) {
                queryWrapper.eq(SysJobLog::getJobName, job.getJobName());
            }
        }
        queryWrapper.orderByDesc(SysJobLog::getCreateTime);
        return PageUtil.resultPageMp(sysJobLogService.page(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(pageNo, pageSize), queryWrapper));
    }
}
