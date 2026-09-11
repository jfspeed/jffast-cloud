package io.github.jpfast.system.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import io.github.jpfast.common.core.base.BaseConstant;
import io.github.jpfast.common.web.domain.dto.R;
import io.github.jpfast.system.domain.vo.MonitorInfo;
import io.github.jpfast.system.service.SysMonitorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 系统监控
 */
@Tag(name = "系统监控")
@RestController
@RequestMapping("/sys/monitor")
public class SysMonitorController {

    @Resource
    private SysMonitorService sysMonitorService;

    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:monitor:view")
    @Operation(summary = "获取系统监控信息")
    @GetMapping("/info")
    public R<MonitorInfo> getInfo() {
        return R.success(sysMonitorService.getMonitorInfo());
    }
}
