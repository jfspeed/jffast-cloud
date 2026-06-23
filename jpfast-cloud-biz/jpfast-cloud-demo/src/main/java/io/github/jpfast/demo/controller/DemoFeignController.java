package io.github.jpfast.demo.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import io.github.jpfast.common.core.base.BaseConstant;
import io.github.jpfast.common.web.domain.dto.R;
import io.github.jpfast.demo.feign.SystemDashboardFeignClient;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 演示 Feign 远程调用。
 * <p>
 * 本 Controller 演示如何通过 {@link SystemDashboardFeignClient}
 * 调用 jpfast-cloud-system 服务的 Dashboard 接口。
 */
@RestController
@RequestMapping("/demo/feign")
@Tag(name = "Feign 调用演示")
public class DemoFeignController {

    @Resource
    private SystemDashboardFeignClient dashboardClient;

    @GetMapping("/stats")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "demo:feign:view")
    @Operation(summary = "远程获取系统仪表盘统计")
    public R getRemoteStats() {
        return dashboardClient.stats();
    }

    @GetMapping("/logTrend")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "demo:feign:view")
    @Operation(summary = "远程获取日志趋势")
    public R getRemoteLogTrend() {
        return dashboardClient.logTrend();
    }

    @GetMapping("/recentLogs")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "demo:feign:view")
    @Operation(summary = "远程获取最近操作日志")
    public R getRemoteRecentLogs() {
        return dashboardClient.recentLogs();
    }
}
