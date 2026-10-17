package cn.jfspeed.demo.controller;

import cn.jfspeed.common.web.domain.dto.R;
import cn.jfspeed.demo.feign.SystemDashboardFeignClient;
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
 * 调用 jffast-cloud-system 服务的 Dashboard 接口。
 *
 * <h3>⚠️ 为什么这里**没有** {@code @SaCheckPermission}（缺陷 #36）</h3>
 * 本服务按设计是"**不鉴权的业务服务**"（鉴权在网关做完，见 pom.xml 里那段说明），
 * 它的 classpath 上**没有 `jffast-system`**。而 base 的权限判定链（`SaTokenStpInterfaceImpl`
 * → `LoginUtil.getPermList()` / `getRoleCodeList()`）依赖：
 * <ol>
 *   <li>会话里的 {@code SysUser} 对象（读角色用，反射调 {@code SysUser.getRoleList()}）——类不在本进程就无法反序列化；</li>
 *   <li>本进程内的 {@code SysMenuService}（超管的权限＝遍历 {@code sys_menu} 的 F 类菜单，
 *       代码是 {@code Class.forName("cn.jfspeed.system.service.SysMenuService")} + {@code SpringUtil.getBean}）。</li>
 * </ol>
 * 两者都拿不到时，权限列表与角色列表**都返回空**，于是 `@SaCheckPermission`（含
 * {@code orRole = super_admin} 兜底）**对所有人一律拒绝**，报
 * {@code NotPermissionException: 无此权限：demo:feign:view} —— 2026-09-23 实测确认。
 * <p>
 * 因此本示例**刻意不加**权限注解：需要细粒度权限时，或者在网关层按路径限权，
 * 或者把 `jffast-system` 加到本服务（会连带把 system 的表/服务拖进本进程，分库部署下不可行），
 * 或者走 Feign 回调 system 校验。详见交付文档缺陷 #36 与 `jffast-cloud/AGENTS.md`。
 *
 * @author jffast
 */
@RestController
@RequestMapping("/demo/feign")
@Tag(name = "Feign 调用演示")
public class DemoFeignController {

    @Resource
    private SystemDashboardFeignClient dashboardClient;

    @GetMapping("/stats")
    @Operation(summary = "远程获取系统仪表盘统计")
    public R getRemoteStats() {
        return dashboardClient.innerStats();
    }

    @GetMapping("/logTrend")
    @Operation(summary = "远程获取日志趋势")
    public R getRemoteLogTrend() {
        return dashboardClient.innerLogTrend();
    }

    @GetMapping("/recentLogs")
    @Operation(summary = "远程获取最近操作日志")
    public R getRemoteRecentLogs() {
        return dashboardClient.innerRecentLogs();
    }
}
