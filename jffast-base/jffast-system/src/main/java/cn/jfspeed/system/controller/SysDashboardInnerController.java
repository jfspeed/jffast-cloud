/*
 * Copyright 2024-2026 jffast
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package cn.jfspeed.system.controller;

import cn.jfspeed.common.web.domain.dto.R;
import cn.jfspeed.system.entity.SysLog;
import cn.jfspeed.system.entity.SysUser;
import cn.jfspeed.system.service.SysLogService;
import cn.jfspeed.system.service.SysUserService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 仪表盘内部接口（供服务间调用的示例数据源，数据口径与 {@link SysDashboardController} 一致）。
 *
 * <h3>为什么这里没有 {@code @SaCheckPermission}</h3>
 * Sa-Token 注解鉴权要求先有登录会话，而「已验签的内部调用」（{@code SignedInternalCallDetector}，
 * 缺陷 #45 的云形态）按设计<b>没有</b> Sa-Token 会话 —— 带注解的目标端点会让所有服务间
 * Feign 调用 401「登录失效」。2026-10-17 跨服务探针实测复现的回归：2026-09-23 修好
 * 「Feign 找不到服务」（缺陷 #48）之后，目标端 {@code /sys/dashboard/stats} 又补上了注解，
 * 等于把内部调用重新挡回门外（{@code /infra/scripts/smoke/probe-cross-service.ps1}）。
 *
 * <h3>安全边界（免注解为什么仍然安全）</h3>
 * <ol>
 *   <li><b>未登录的直连请求</b>：进入控制器之前 {@code SaInterceptor} 已经执行
 *       {@code StpUtil.checkLogin()}，直接 401。</li>
 *   <li><b>伪造 {@code X-User-Id} / {@code X-User-Sign} 的请求</b>：{@code UserContextFilter}
 *       用共享密钥（{@code jffast.cloud.internal.sign-secret}）验签，签名对不上等于匿名，
 *       与「未登录」同一条路。</li>
 *   <li><b>已验签内部调用</b>（网关代理后的请求 / 服务间 Feign 透传）：放行。</li>
 *   <li><b>已登录用户</b>：放行 —— 需要权限语义的浏览器侧请继续调用
 *       {@code /sys/dashboard/stats} 系列。</li>
 * </ol>
 * 「内部接口不由注解授权，改由签名层 + 登录校验双层把关」正是 {@code SignedInternalCallDetector}
 * javadoc（缺陷 #45/#36）约定的工作方式；本控制器是该约定的可运行示例。
 *
 * @author jffast
 */
@RestController
@RequestMapping("/sys/dashboard")
@Tag(name = "仪表盘内部接口")
public class SysDashboardInnerController {

    @Resource
    private SysUserService userService;

    @Resource
    private SysLogService sysLogService;

    @GetMapping("/inner/stats")
    @Operation(summary = "获取仪表盘统计数据（服务间内部接口）")
    public R innerStats() {
        Map<String, Object> stats = new HashMap<>();

        long userCount = userService.count();
        long todayLogCount = getTodayLogCount();
        long successLogCount = getSuccessLogCount();
        long failLogCount = getFailLogCount();

        stats.put("userCount", userCount);
        stats.put("todayLogCount", todayLogCount);
        stats.put("successLogCount", successLogCount);
        stats.put("failLogCount", failLogCount);

        return R.success(stats);
    }

    @GetMapping("/inner/logTrend")
    @Operation(summary = "获取最近7天操作日志趋势（服务间内部接口）")
    public R innerLogTrend() {
        List<Map<String, Object>> trend = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            LocalDateTime start = date.atStartOfDay();
            LocalDateTime end = date.atTime(LocalTime.MAX);
            QueryWrapper<SysLog> qw = new QueryWrapper<>();
            qw.ge("create_time", start);
            qw.le("create_time", end);
            long count = sysLogService.count(qw);

            QueryWrapper<SysLog> successQw = new QueryWrapper<>();
            successQw.ge("create_time", start);
            successQw.le("create_time", end);
            successQw.eq("state", "成功");
            long successCount = sysLogService.count(successQw);

            Map<String, Object> item = new HashMap<>();
            item.put("date", date.toString());
            item.put("count", count);
            item.put("successCount", successCount);
            trend.add(item);
        }
        return R.success(trend);
    }

    @GetMapping("/inner/recentLogs")
    @Operation(summary = "获取最近操作日志（服务间内部接口）")
    public R innerRecentLogs() {
        QueryWrapper<SysLog> qw = new QueryWrapper<>();
        qw.orderByDesc("create_time");
        qw.last("LIMIT 10");
        List<SysLog> logs = sysLogService.list(qw);
        return R.success(logs);
    }

    private long getTodayLogCount() {
        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = LocalDate.now().atTime(LocalTime.MAX);
        QueryWrapper<SysLog> qw = new QueryWrapper<>();
        qw.ge("create_time", start);
        qw.le("create_time", end);
        return sysLogService.count(qw);
    }

    private long getSuccessLogCount() {
        QueryWrapper<SysLog> qw = new QueryWrapper<>();
        qw.eq("state", "成功");
        return sysLogService.count(qw);
    }

    private long getFailLogCount() {
        QueryWrapper<SysLog> qw = new QueryWrapper<>();
        qw.eq("state", "失败");
        return sysLogService.count(qw);
    }
}
