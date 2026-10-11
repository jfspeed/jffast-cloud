package cn.jfspeed.system.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.jfspeed.common.core.base.BaseConstant;
import cn.jfspeed.common.data.base.BaseController;
import cn.jfspeed.common.web.domain.dto.R;
import cn.jfspeed.log.annotation.SLog;
import cn.jfspeed.security.annotation.DistributedLock;
import cn.jfspeed.security.annotation.Idempotent;
import cn.jfspeed.security.annotation.RateLimit;
import cn.jfspeed.system.entity.SysConfig;
import cn.jfspeed.system.service.SysConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

/**
 * @author jffast
 */
@RestController
@RequestMapping("/sys/config")
@Tag(name = "参数配置")
public class SysConfigController extends BaseController<SysConfigService, SysConfig> {

    @GetMapping("/page")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:config:view")
    @Operation(summary = "分页查询")
    public R page(@RequestParam(defaultValue = "1") Integer pageNo,
                  @RequestParam(defaultValue = "10") Integer pageSize,
                  @RequestParam(required = false) String configName,
                  @RequestParam(required = false) String configKey) {
        return R.success(service.page(pageNo, pageSize, configName, configKey));
    }

    @GetMapping("/detail/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:config:view")
    @Operation(summary = "详情")
    public R detail(@PathVariable("id") Long id) {
        return R.success(service.getById(id));
    }

    @SLog(title = "新增参数配置")
    @PostMapping("/create")
    @RateLimit(value = "default")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:config:add")
    @Idempotent(expire = 5)
    @Operation(summary = "新增")
    public R create(@RequestBody SysConfig entity) {
        if (service.hasConfigKey(entity.getConfigKey(), null)) {
            return R.error("参数键名已存在");
        }
        service.save(entity);
        return R.success();
    }

    @SLog(title = "修改参数配置")
    @PutMapping("/update")
    @DistributedLock(key = "'config:' + #entity.id", expireTime = 10000)
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:config:update")
    @Idempotent(expire = 5)
    @Operation(summary = "修改")
    public R update(@RequestBody SysConfig entity) {
        if (service.hasConfigKey(entity.getConfigKey(), entity.getId())) {
            return R.error("参数键名已存在");
        }
        service.updateById(entity);
        return R.success();
    }

    @SLog(title = "删除参数配置")
    @DeleteMapping("/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:config:delete")
    @Operation(summary = "删除")
    public R delete(@PathVariable("id") Long id) {
        SysConfig config = service.getById(id);
        if (config != null && config.getSystemBuiltin() != null && config.getSystemBuiltin() == 1) {
            return R.error("系统内置参数不可删除");
        }
        service.removeById(id);
        return R.success();
    }

    @GetMapping("/getValue")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:config:view")
    @Operation(summary = "根据参数键名获取参数值")
    public R getValue(@RequestParam String configKey) {
        return R.success(service.getConfigValue(configKey));
    }
}
