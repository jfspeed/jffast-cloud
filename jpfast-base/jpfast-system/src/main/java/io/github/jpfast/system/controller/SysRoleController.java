package io.github.jpfast.system.controller;


import cn.dev33.satoken.annotation.SaCheckPermission;
import io.github.jpfast.common.core.util.generator.IdUtils;
import cn.hutool.extra.pinyin.PinyinUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import io.github.jpfast.common.core.base.BaseConstant;
import io.github.jpfast.common.data.base.BaseController;
import io.github.jpfast.common.core.util.page.PageReq;
import io.github.jpfast.common.core.util.page.PageRes;
import io.github.jpfast.system.entity.SysRole;
import io.github.jpfast.system.entity.SysUser;
import io.github.jpfast.system.service.SysMenuService;
import io.github.jpfast.system.service.SysRoleService;
import io.github.jpfast.system.service.SysUserService;
import io.github.jpfast.log.annotation.SLog;
import io.github.jpfast.security.annotation.DistributedLock;
import io.github.jpfast.security.annotation.RateLimit;
import io.github.jpfast.common.web.domain.dto.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.Map;

@RestController
@RequestMapping("/sys/role")
@Tag(name = "角色管理")
public class SysRoleController extends BaseController<SysRoleService,SysRole> {

    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysMenuService sysMenuService;

    @GetMapping("/page")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:role:view")
    @Operation(summary = "列表")
    public R<PageRes<SysRole>> list(@RequestParam Map<String,String> map, @ParameterObject PageReq pageReq) {
        return R.success(service.page(map,pageReq));
    }

    @GetMapping("/detail/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:role:view")
    @Operation(summary = "根据id获取信息")
    public R getById(@PathVariable("id") Long id) {
        return R.success(service.getById(id));
    }

    @SLog(title = "生成角色代码")
    @GetMapping("/createDictCode")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:role:view")
    @Operation(summary = "生成角色代码")
    public R createDictCode(String roleName) {
        String roleKey = PinyinUtil.getFirstLetter(roleName,"").toUpperCase();
        return R.success(roleKey);
    }

    @SLog(title = "新增角色")
    @PostMapping("/create")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:role:add")
    @RateLimit(value = "default")
    @Operation(summary = "新增角色")
    public R insert(@RequestBody SysRole role) {
        String conflict = service.checkRoleNameAndKey(role.getRoleName(), role.getRoleKey(), role.getId());
        if (conflict != null) {
            return R.error(conflict);
        }
        role.setId(IdUtils.snowflakeShort());
        service.saveRole(role);
        return R.success();
    }

    @SLog(title = "修改角色")
    @PutMapping("/update")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:role:update")
    @DistributedLock(key = "'role:' + #role.id", expireTime = 10000)
    @Operation(summary = "修改角色")
    public R update(@RequestBody SysRole role) {
        String conflict = service.checkRoleNameAndKey(role.getRoleName(), role.getRoleKey(), role.getId());
        if (conflict != null) {
            return R.error(conflict);
        }
        service.saveRole(role);
        return R.success();
    }

    @SLog(title = "删除角色")
    @DeleteMapping("/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:role:delete")
    @Operation(summary = "删除角色")
    public R delete(@PathVariable("id") Long [] id) {
        for (Long roleId : id) {
            SysRole role = service.getById(roleId);
            if (BaseConstant.ROLE_ID_SUPER_ADMIN.equals(String.valueOf(roleId))) {
                return R.error("超级管理员角色禁止删除");
            }
            QueryWrapper<SysUser> queryWrapper = new QueryWrapper<>();
            queryWrapper.apply("FIND_IN_SET({0},role_id)", roleId);
            long count = sysUserService.count(queryWrapper);
            if (count>0){
                return R.error(String.format("%1$s已分配，不能删除", role.getRoleName()));
            }else {
                service.removeById(roleId);
            }
            service.insertRoleMenu(roleId,new Long[0]);
            sysMenuService.deleteRolePerm(roleId);
            service.insertRoleDept(roleId,new Long[0]);
        }
        return R.success();
    }

    @GetMapping("/roleSelect")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:role:view")
    @Operation(summary = "角色下拉框")
    public R roleSelect() {
        QueryWrapper<SysRole> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("create_time");
        return R.success(service.list(queryWrapper));
    }
}
