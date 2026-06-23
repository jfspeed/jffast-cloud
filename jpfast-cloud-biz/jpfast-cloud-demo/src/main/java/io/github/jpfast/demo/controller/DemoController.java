package io.github.jpfast.demo.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import io.github.jpfast.common.core.base.BaseConstant;
import io.github.jpfast.common.core.util.page.PageReq;
import io.github.jpfast.common.core.util.page.PageRes;
import io.github.jpfast.common.data.base.BaseController;
import io.github.jpfast.common.data.util.page.PageUtil;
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
}
