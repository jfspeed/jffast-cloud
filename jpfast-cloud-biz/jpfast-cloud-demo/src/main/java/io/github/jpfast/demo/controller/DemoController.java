package io.github.jpfast.demo.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import io.github.jpfast.common.core.base.BaseConstant;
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

@Tag(name = "示例管理")
@RestController
@RequestMapping("/demo")
public class DemoController extends BaseController<DemoService, DemoEntity> {

    @Operation(summary = "分页查询")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "demo:manage:view")
    @GetMapping("/page")
    public R<PageRes<DemoEntity>> page(@RequestParam(required = false) String name,
                                       PageReq pageReq) {
        return R.success(PageUtil.resultPageMp(
                service.page(service.lambdaQuery()
                        .like(name != null, DemoEntity::getName, name)
                        .page(PageUtil.getPageMp(pageReq)))));
    }

    @Operation(summary = "详情")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "demo:manage:view")
    @GetMapping("/detail/{id}")
    public R<?> detail(@PathVariable Long id) {
        return R.success(service.getById(id));
    }

    @Operation(summary = "新增")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "demo:manage:add")
    @PostMapping("/create")
    @SLog(title = "示例管理-新增")
    @RateLimit(value = "default")
    public R<?> create(@RequestBody DemoEntity entity) {
        return R.success(service.save(entity));
    }

    @Operation(summary = "修改")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "demo:manage:update")
    @PutMapping("/update")
    @SLog(title = "示例管理-修改")
    public R<?> update(@RequestBody DemoEntity entity) {
        return R.success(service.updateById(entity));
    }

    @Operation(summary = "删除")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "demo:manage:delete")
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
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "demo:manage:view")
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
        return R.fail("系统繁忙，请稍后重试（" + ex.getClass().getSimpleName() + "）");
    }
}
