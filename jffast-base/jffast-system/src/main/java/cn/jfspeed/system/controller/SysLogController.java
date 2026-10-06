package cn.jfspeed.system.controller;


import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.jfspeed.system.domain.dto.SysLogQueryRequest;
import cn.jfspeed.common.core.base.BaseConstant;
import cn.jfspeed.common.data.base.BaseController;
import cn.jfspeed.common.core.util.page.PageReq;
import cn.jfspeed.system.entity.SysLog;
import cn.jfspeed.system.service.SysLogService;
import cn.jfspeed.common.web.domain.dto.R;
import cn.jfspeed.log.annotation.SLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;


/**
 * @author jffast
 */
@RestController
@RequestMapping("/sys/log")
@Tag(name = "日志管理")
public class SysLogController extends BaseController<SysLogService, SysLog> {

    @GetMapping("/page")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:log:view")
    @Operation(summary = "日志列表")
    public R list(SysLogQueryRequest sysLog, PageReq pageQuery) {
        return R.success(service.page(sysLog,pageQuery));
    }

    @GetMapping("/titleList")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:log:view")
    @Operation(summary = "日志标题列表")
    public R titleList() {
        List<String> titles = service.titleList();
        return R.success(titles);
    }

    @SLog(title = "清理历史日志")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:log:delete")
    @Operation(summary = "清理指定天数前的日志")
    @DeleteMapping("/clean")
    public R<Integer> clean(@RequestParam(defaultValue = "90") int days) {
        int count = service.cleanLogs(days);
        return R.success(count);
    }
}
