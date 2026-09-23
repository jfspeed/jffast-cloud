package io.github.jpfast.demo.controller;

import io.github.jpfast.common.core.util.page.PageReq;
import io.github.jpfast.common.core.util.page.PageRes;
import io.github.jpfast.common.data.base.BaseController;
import io.github.jpfast.common.data.util.page.PageUtil;
import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import io.github.jpfast.common.web.domain.dto.R;
import io.github.jpfast.demo.entity.DemoEntity;
import io.github.jpfast.demo.service.DemoService;
import io.github.jpfast.log.annotation.SLog;
import io.github.jpfast.security.annotation.RateLimit;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

/**
 * 示例管理（本服务是"**不鉴权的业务服务**"，鉴权在网关做完 —— 详见 pom.xml 与
 * {@link DemoFeignController} 的类注释）。
 *
 * <h3>⚠️ 这里刻意**不使用** {@code @SaCheckPermission}（缺陷 #36）</h3>
 * 本服务的 classpath 上没有 `jpfast-system`，而 base 的权限判定链
 * （`SaTokenStpInterfaceImpl` → `LoginUtil.getPermList()` / `getRoleCodeList()`）依赖
 * 会话里的 `SysUser` 对象与进程内的 `SysMenuService`（超管权限＝遍历 `sys_menu` 的 F 类菜单）。
 * 两者不可得时权限/角色列表都为空，`@SaCheckPermission`（含 `orRole = super_admin` 兜底）
 * **对所有人一律拒绝**，2026-09-23 实测确认（`NotPermissionException: 无此权限：demo:manage:view`）。
 * 所以示例里不加权限注解：需要细粒度权限时，走网关按路径限权，或把 `jpfast-system`
 * 加到本服务，或 Feign 回调 system 校验。详见交付文档缺陷 #36 与 `jpfast-cloud/AGENTS.md`。
 */
@Tag(name = "示例管理")
@RestController
@RequestMapping("/demo")
public class DemoController extends BaseController<DemoService, DemoEntity> {

    @Operation(summary = "分页查询")
    @GetMapping("/page")
    public R<PageRes<DemoEntity>> page(@RequestParam(required = false) String name,
                                       PageReq pageReq) {
        return R.success(PageUtil.resultPageMp(
                service.page(service.lambdaQuery()
                        .like(name != null, DemoEntity::getName, name)
                        .page(PageUtil.getPageMp(pageReq)))));
    }

    @Operation(summary = "详情")
    @GetMapping("/detail/{id}")
    public R<?> detail(@PathVariable Long id) {
        return R.success(service.getById(id));
    }

    @Operation(summary = "新增")
    @PostMapping("/create")
    @SLog(title = "示例管理-新增")
    @RateLimit(value = "default")
    public R<?> create(@RequestBody DemoEntity entity) {
        return R.success(service.save(entity));
    }

    @Operation(summary = "修改")
    @PutMapping("/update")
    @SLog(title = "示例管理-修改")
    public R<?> update(@RequestBody DemoEntity entity) {
        return R.success(service.updateById(entity));
    }

    @Operation(summary = "删除")
    @DeleteMapping("/{id}")
    @SLog(title = "示例管理-删除")
    public R<?> delete(@PathVariable Long id) {
        return R.success(service.removeById(id));
    }

    /**
     * Sentinel 限流示例：方法级限流，配置限流规则后访问此接口可触发限流。
     * <p>
     * 限流规则可通过 Nacos 配置：
     * <pre>
     * [
     *   {
     *     "resource": "sentinelDemo",
     *     "grade": 1,
     *     "count": 2,
     *     "strategy": 0,
     *     "controlBehavior": 0
     *   }
     * ]
     * </pre>
     * <p>
     * 测试方式：启动服务后，通过 Sentinel Dashboard 配置限流规则，或在 Nacos 中配置规则，
     * 然后快速刷新此接口，触发限流后会返回 blockHandler 指定的降级响应。
     *
     * @param id 示例 ID
     * @return 示例数据或限流降级响应
     */
    @Operation(summary = "Sentinel 限流示例")
    @GetMapping("/sentinel/{id}")
    @SentinelResource(value = "sentinelDemo", blockHandler = "sentinelBlockHandler")
    public R<?> sentinelDemo(@PathVariable Long id) {
        return R.success(service.getById(id));
    }

    /**
     * Sentinel 限流降级处理方法：当 sentinelDemo 触发限流时，返回此降级响应。
     *
     * @param id    示例 ID
     * @param ex    限流异常
     * @return 限流降级响应
     */
    public R<?> sentinelBlockHandler(Long id, BlockException ex) {
        return R.error("系统繁忙，请稍后重试（" + ex.getClass().getSimpleName() + "）");
    }
}
