package cn.jfspeed.system.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.jfspeed.common.core.base.BaseConstant;
import cn.jfspeed.common.core.util.page.PageReq;
import cn.jfspeed.common.core.util.page.PageRes;
import cn.jfspeed.common.web.domain.dto.R;
import cn.jfspeed.log.annotation.SLog;
import cn.jfspeed.system.entity.SysNotificationTemplateGroup;
import cn.jfspeed.system.service.SysNotificationTemplateGroupService;
import cn.jfspeed.security.annotation.Idempotent;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.util.List;

/**
 * 通知模板分组
 *
 * @author jffast
 */
@Tag(name = "通知模板分组")
@RestController
@RequestMapping("/sys/notification/template/group")
@ConditionalOnProperty(name = "jffast.system.notification.enabled", havingValue = "true")
public class SysNotificationTemplateGroupController {

    @Resource
    private SysNotificationTemplateGroupService groupService;

    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:notification:template:view")
    @Operation(summary = "分页查询分组")
    @GetMapping("/page")
    public R<PageRes<SysNotificationTemplateGroup>> page(SysNotificationTemplateGroup param, PageReq pageReq) {
        return R.success(groupService.page(param, pageReq));
    }

    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:notification:template:view")
    @Operation(summary = "查询所有启用分组")
    @GetMapping("/list")
    public R<List<SysNotificationTemplateGroup>> list() {
        return R.success(groupService.listEnabled());
    }

    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:notification:template:add")
    @SLog(title = "新增通知模板分组")
    @Idempotent(expire = 5)
    @Operation(summary = "新增分组")
    @PostMapping("/create")
    public R<Void> create(@RequestBody SysNotificationTemplateGroup entity) {
        groupService.save(entity);
        return R.success();
    }

    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:notification:template:edit")
    @SLog(title = "修改通知模板分组")
    @Idempotent(expire = 5)
    @Operation(summary = "修改分组")
    @PutMapping("/update")
    public R<Void> update(@RequestBody SysNotificationTemplateGroup entity) {
        groupService.updateById(entity);
        return R.success();
    }

    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:notification:template:delete")
    @SLog(title = "删除通知模板分组")
    @Operation(summary = "删除分组")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        groupService.removeById(id);
        return R.success();
    }
}
