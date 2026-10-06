package cn.jfspeed.system.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.jfspeed.common.core.base.BaseConstant;
import cn.jfspeed.common.data.base.BaseController;
import cn.jfspeed.common.web.domain.dto.R;
import cn.jfspeed.common.core.util.page.PageReq;
import cn.jfspeed.log.annotation.SLog;
import cn.jfspeed.system.domain.dto.SysJobLogQueryRequest;
import cn.jfspeed.system.entity.SysJobLog;
import cn.jfspeed.system.service.SysJobLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

/**
 * @author jffast
 */
@RestController
@RequestMapping("/sys/job/log")
@Tag(name = "任务执行日志")
public class SysJobLogController extends BaseController<SysJobLogService, SysJobLog> {

    @GetMapping("/page")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:job:view")
    @Operation(summary = "任务执行日志列表")
    public R page(SysJobLogQueryRequest query, PageReq pageReq) {
        return R.success(service.page(query, pageReq));
    }

    @SLog(title = "清空任务执行日志")
    @DeleteMapping("/clean")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:job:delete")
    @Operation(summary = "清空任务执行日志")
    public R clean() {
        service.clean();
        return R.success();
    }
}
