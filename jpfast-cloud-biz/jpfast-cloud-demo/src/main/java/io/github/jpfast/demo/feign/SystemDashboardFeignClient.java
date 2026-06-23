package io.github.jpfast.demo.feign;

import io.github.jpfast.common.web.domain.dto.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 示例 Feign 客户端：调用 jpfast-cloud-system 服务的 Dashboard 接口。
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
 *   <li>返回类型 R 为 jpfast 统一响应体，Feign 会自动反序列化</li>
 * </ul>
 */
@FeignClient(name = "jpfast-cloud-system", path = "/sys/dashboard")
public interface SystemDashboardFeignClient {

    /**
     * 获取仪表盘统计数据
     */
    @GetMapping("/stats")
    R stats();

    /**
     * 获取最近 7 天操作日志趋势
     */
    @GetMapping("/logTrend")
    R logTrend();

    /**
     * 获取最近操作日志
     */
    @GetMapping("/recentLogs")
    R recentLogs();
}
