package io.github.jpfast.system.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import cn.dev33.satoken.annotation.SaCheckPermission;
import io.github.jpfast.common.core.base.BaseConstant;
import io.github.jpfast.common.core.util.page.PageReq;
import io.github.jpfast.common.data.base.BaseController;
import io.github.jpfast.common.web.domain.dto.R;
import io.github.jpfast.job.domain.JobTargetInfo;
import io.github.jpfast.job.scanner.JobAnnotationScanner;
import io.github.jpfast.log.annotation.SLog;
import io.github.jpfast.security.annotation.DistributedLock;
import io.github.jpfast.security.annotation.RateLimit;
import io.github.jpfast.system.domain.dto.SysJobQueryRequest;
import io.github.jpfast.system.entity.SysJob;
import io.github.jpfast.system.service.SysJobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/sys/job")
@Tag(name = "定时任务管理")
public class SysJobController extends BaseController<SysJobService, SysJob> {

    private final JobAnnotationScanner jobAnnotationScanner;

    public SysJobController(SysJobService service, JobAnnotationScanner jobAnnotationScanner) {
        this.service = service;
        this.jobAnnotationScanner = jobAnnotationScanner;
    }

    @GetMapping("/page")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:job:view")
    @Operation(summary = "定时任务列表")
    public R page(SysJobQueryRequest query, PageReq pageReq) {
        return R.success(service.page(query, pageReq));
    }

    @GetMapping("/detail/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:job:view")
    @Operation(summary = "定时任务详情")
    public R detail(@PathVariable("id") Long id) {
        return R.success(service.getById(id));
    }

    @SLog(title = "新增定时任务")
    @PostMapping("/create")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:job:add")
    @RateLimit(value = "default")
    @Operation(summary = "新增定时任务")
    public R create(@RequestBody SysJob job) {
        service.createJob(job);
        return R.success();
    }

    @SLog(title = "修改定时任务")
    @PutMapping("/update")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:job:update")
    @DistributedLock(key = "'job:' + #job.id", expireTime = 10000)
    @Operation(summary = "修改定时任务")
    public R update(@RequestBody SysJob job) {
        service.updateJob(job);
        return R.success();
    }

    @SLog(title = "删除定时任务")
    @DeleteMapping("/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:job:delete")
    @Operation(summary = "删除定时任务")
    public R delete(@PathVariable("id") Long id) {
        service.deleteJob(id);
        return R.success();
    }

    @SLog(title = "暂停定时任务")
    @PutMapping("/pause/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:job:update")
    @Operation(summary = "暂停定时任务")
    public R pause(@PathVariable("id") Long id) {
        service.pauseJob(id);
        return R.success();
    }

    @SLog(title = "恢复定时任务")
    @PutMapping("/resume/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:job:update")
    @Operation(summary = "恢复定时任务")
    public R resume(@PathVariable("id") Long id) {
        service.resumeJob(id);
        return R.success();
    }

    @SLog(title = "立即执行定时任务")
    @PutMapping("/trigger/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:job:trigger")
    @Operation(summary = "立即执行定时任务")
    public R trigger(@PathVariable("id") Long id) {
        service.triggerJob(id);
        return R.success();
    }

    @GetMapping("/checkCron")
    @Operation(summary = "校验CRON表达式")
    public R checkCron(@RequestParam("cronExpression") String cronExpression) {
        return R.success(service.checkCron(cronExpression));
    }

    @GetMapping("/nextExecution")
    @Operation(summary = "获取下次执行时间")
    public R nextExecution(@RequestParam("cronExpression") String cronExpression) {
        return R.success(service.getNextExecution(cronExpression));
    }

    @GetMapping("/targets")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:job:view")
    @Operation(summary = "获取可用的调用目标列表")
    public R targets() {
        List<JobTargetInfo> targets = jobAnnotationScanner.getJobTargets();
        return R.success(targets);
    }

    @GetMapping("/log/page")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:job:view")
    @Operation(summary = "任务执行日志分页查询")
    public R logPage(@RequestParam(required = false) Long jobId,
                     @RequestParam(defaultValue = "1") Integer pageNo,
                     @RequestParam(defaultValue = "10") Integer pageSize) {
        return R.success(service.pageJobLog(jobId, pageNo, pageSize));
    }
}
