package io.github.jpfast.system.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import io.github.jpfast.common.core.base.BaseConstant;
import io.github.jpfast.common.core.util.page.PageReq;
import io.github.jpfast.common.core.util.page.PageRes;
import io.github.jpfast.common.web.domain.dto.R;
import io.github.jpfast.log.annotation.SLog;
import io.github.jpfast.system.entity.SysNotificationTemplate;
import io.github.jpfast.system.service.SysNotificationTemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.util.Map;

/**
 * 通知模板
 */
@Tag(name = "通知模板")
@RestController
@RequestMapping("/sys/notification/template")
@ConditionalOnProperty(name = "jpfast.system.notification.enabled", havingValue = "true")
public class SysNotificationTemplateController {

    @Resource
    private SysNotificationTemplateService templateService;

    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:notification:template:view")
    @Operation(summary = "分页查询模板")
    @GetMapping("/page")
    public R<PageRes<SysNotificationTemplate>> page(SysNotificationTemplate param, PageReq pageReq) {
        return R.success(templateService.page(param, pageReq));
    }

    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:notification:template:view")
    @Operation(summary = "模板详情")
    @GetMapping("/detail/{id}")
    public R<SysNotificationTemplate> detail(@PathVariable Long id) {
        return R.success(templateService.getById(id));
    }

    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:notification:template:add")
    @SLog(title = "新增通知模板")
    @Operation(summary = "新增模板")
    @PostMapping("/create")
    public R<Void> create(@RequestBody SysNotificationTemplate entity) {
        templateService.save(entity);
        return R.success();
    }

    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:notification:template:edit")
    @SLog(title = "修改通知模板")
    @Operation(summary = "修改模板")
    @PutMapping("/update")
    public R<Void> update(@RequestBody SysNotificationTemplate entity) {
        templateService.updateById(entity);
        return R.success();
    }

    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:notification:template:delete")
    @SLog(title = "删除通知模板")
    @Operation(summary = "删除模板")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        templateService.removeById(id);
        return R.success();
    }

    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:notification:template:view")
    @Operation(summary = "根据编码渲染模板")
    @PostMapping("/render/{code}")
    public R<Map<String, String>> render(@PathVariable String code, @RequestBody Map<String, Object> params) {
        Map<String, String> result = templateService.renderByCode(code, params);
        return result != null ? R.success(result) : R.error("模板不存在或已禁用");
    }
}
