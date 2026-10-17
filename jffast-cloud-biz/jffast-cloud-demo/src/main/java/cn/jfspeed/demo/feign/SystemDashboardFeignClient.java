package cn.jfspeed.demo.feign;

import cn.jfspeed.common.web.domain.dto.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 示例 Feign 客户端：调用 jffast-cloud-system 服务的 Dashboard 接口。
 * <p>
 * 使用方式：直接注入 {@code SystemDashboardFeignClient} 即可。
 * <pre>
 * {@literal @}Resource
 * private SystemDashboardFeignClient dashboardClient;
 *
 * R stats = dashboardClient.stats();
 * </pre>
 *
 * <p>
 * 注意事项：
 * <ul>
 *   <li>name 值必须与被调用服务的 spring.application.name 一致</li>
 *   <li>路径必须与目标 Controller 的 @RequestMapping 保持一致</li>
 *   <li>返回类型 R 为 jffast 统一响应体，Feign 会自动反序列化</li>
 * </ul>
 */
// name 必须是**目标服务在 Nacos 注册的 spring.application.name**，即 jffast-system-service
// （见 jffast-cloud-biz/jffast-cloud-system/src/main/resources/application.yml 的 spring.application.name，
//  以及网关路由 uri: lb://jffast-system-service）。
// 2026-09-22 端到端验收实测：写成构件名 jffast-cloud-system 时，Feign 在负载均衡阶段就找不到实例 ->
// GET /api/demo/feign/stats 返回 500「系统异常」，**且不会走 FeignErrorDecoder**（它是给"有 HTTP 响应的
// 错误"用的，找不到服务是连接层异常），排查时容易误判成下游接口报错。本类自己的注释第 21 行早已写明
// 这条规则，但代码没遵守——这正是"注释对了、代码没对"的典型。
/**
 * @author jffast
 */
// 目标前缀 /internal/** 刻意不在网关路由（网关只路由 /api/sys 等业务前缀）：
// 内部端点若挂在 /sys 下，网关会给每个已登录用户的请求签名，下游无法区分
// 「浏览器」与「Feign」，等于把全量日志接口暴露给任意登录用户（2026-10-17 评审）。
@FeignClient(name = "jffast-system-service", path = "/internal/dashboard")
public interface SystemDashboardFeignClient {

    /**
     * 获取仪表盘统计数据
     */
    // 目标端点 = SysDashboardInnerController（无 @SaCheckPermission，权限由显式校验补齐）：
    // Sa-Token 注解鉴权要求登录会话，与「已验签内部调用无会话」的设计冲突（缺陷 #36/#45）；
    // 数据口径与 /sys/dashboard/stats 一致，见 base 侧 SysDashboardInnerController javadoc。
    @GetMapping("/stats")
    R innerStats();

    /**
     * 获取最近 7 天操作日志趋势
     */
    @GetMapping("/logTrend")
    R innerLogTrend();

    /**
     * 获取最近操作日志
     */
    @GetMapping("/recentLogs")
    R innerRecentLogs();
}
