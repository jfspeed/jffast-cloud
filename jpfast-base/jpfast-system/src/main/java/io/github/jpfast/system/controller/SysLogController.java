package io.github.jpfast.system.controller;


import cn.dev33.satoken.annotation.SaCheckPermission;
import io.github.jpfast.system.domain.dto.SysLogQueryRequest;
import io.github.jpfast.common.core.base.BaseConstant;
import io.github.jpfast.common.data.base.BaseController;
import io.github.jpfast.common.core.util.page.PageReq;
import io.github.jpfast.system.entity.SysLog;
import io.github.jpfast.system.service.SysLogService;
import io.github.jpfast.common.web.domain.dto.R;
import io.github.jpfast.log.annotation.SLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;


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
