package io.github.jpfast.system.controller;


import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import cn.dev33.satoken.annotation.SaCheckPermission;
import io.github.jpfast.common.core.base.BaseConstant;
import io.github.jpfast.common.core.util.TreeUtil;
import io.github.jpfast.common.core.util.generator.IdUtils;
import io.github.jpfast.common.data.base.BaseController;
import io.github.jpfast.common.web.domain.dto.R;
import io.github.jpfast.log.annotation.SLog;
import io.github.jpfast.security.annotation.DistributedLock;
import io.github.jpfast.security.annotation.RateLimit;
import io.github.jpfast.system.entity.SysDept;
import io.github.jpfast.system.entity.SysUser;
import io.github.jpfast.system.service.SysDeptService;
import io.github.jpfast.system.service.SysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;

@RestController
@RequestMapping("/sys/dept")
@Tag(name = "部门管理")
public class SysDeptController extends BaseController<SysDeptService,SysDept> {

    @Resource
    private SysUserService sysUserService;

    @GetMapping("/page")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:dept:view")
    @Operation(summary = "部门树列表")
    public R list(@RequestParam Map<String,Object> map) {
        List<SysDept> list = service.list(map);
        return R.success(TreeUtil.buildTreeIsRoot(list,BaseConstant.PARENT_ID));
    }

    @GetMapping("/all")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:dept:view")
    @Operation(summary = "获取全部部门")
    public R<List<SysDept>> all() {
        return R.success(service.list(new HashMap<>()));
    }

    @GetMapping("/detail/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:dept:view")
    @Operation(summary = "根据id获取信息")
    public R getById(@PathVariable("id") Long id) {
        return R.success(service.getById(id));
    }

    @GetMapping(value = "/roleDeptTree/{roleId}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:dept:view")
    @Operation(summary = "加载对应角色部门列表树")
    public R roleDeptTree(@PathVariable("roleId") Long roleId) {
        Map<String,Object> params = new HashMap<>();
        List<SysDept> deptList = service.list(params);
        Map<String,Object> map = new HashMap<>();
        map.put("deptList", TreeUtil.buildTreeIsRoot(deptList,BaseConstant.PARENT_ID));
        params.put("id",roleId);
        map.put("checkedKeys", service.selectIdListByRoleId(params));
        return R.success(map);
    }
    @GetMapping(value = "/userDeptTree/{userId}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:dept:view")
    @Operation(summary = "加载对应用户部门列表树")
    public R userDeptTree(@PathVariable("userId") Long userId) {
        Map<String,Object> params = new HashMap<>();
        List<SysDept> deptList = service.list(params);
        Map<String,Object> map = new HashMap<>();
        map.put("deptList", TreeUtil.buildTreeIsRoot(deptList,BaseConstant.PARENT_ID));
        params.put("id",userId);
        SysUser user = sysUserService.getById(userId);
        Long deptId = null;
        if (user != null) {
            deptId = user.getDeptId();
        }

        map.put("checkedKeys", deptId != null ? String.valueOf(deptId) : "");
        return R.success(map);
    }

    @SLog(title = "新增部门")
    @PostMapping("/create")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:dept:add")
    @RateLimit(value = "default")
    @Operation(summary = "新增部门")
    public R insert(@RequestBody SysDept dept) {
        if (service.checkDeptName(dept)) {
            return R.error("名称已存在");
        }
        dept.setId(IdUtils.snowflakeShort());
        if (dept.getParentId() == null) {
            dept.setParentId(BaseConstant.PARENT_ID);
            dept.setLevel(1);
        } else{
            if (BaseConstant.PARENT_ID.equals(dept.getParentId())) {
                dept.setLevel(2);
            } else {
                SysDept parentDept = service.getById(dept.getParentId());
                if (parentDept == null) {
                    return R.error("父级部门不存在："+dept.getParentId());
                }
                dept.setLevel(parentDept.getLevel()+1);
            }

        }
        service.save(dept);
        return R.success();
    }

    @SLog(title = "修改部门")
    @PutMapping("/update")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:dept:update")
    @DistributedLock(key = "'dept:' + #dept.id", expireTime = 10000)
    @Operation(summary = "修改部门")
    public R update(@RequestBody SysDept dept) {
        if (service.checkDeptName(dept)) {
            return R.error("名称已存在");
        }
        if (dept.getId()!=null && dept.getParentId()!=null && dept.getParentId().equals(dept.getId())){
            return R.error("修改失败，上级不能是自己");
        }
        service.updateById(dept);
        return R.success();
    }

    @SLog(title = "删除部门")
    @DeleteMapping("/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:dept:delete")
    @Operation(summary = "删除部门")
    public R delete(@PathVariable("id") Long id) {
        if (service.hasChildByDeptId(id)) {
            return R.error("存在下级,不允许删除");
        }
        if (service.checkDeptExistUser(id)) {
            return R.error("该组织存在用户，不允许删除");
        }
        if (service.checkDeptExistRole(id)) {
            return R.error("该组织已分配了角色，不允许删除");
        }
        service.removeById(id);
        return R.success();
    }

    @GetMapping("/deptUserTree")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:dept:view")
    @Operation(summary = "部门用户树（部门+人员）")
    public R deptUserTree() {
        return R.success(service.deptUserTree());
    }

    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:dept:view")
    @Operation(summary = "部门用户统计")
    @GetMapping("/userCount")
    public R<Map<String, Object>> userCount() {
        Map<String, Object> result = new HashMap<>();
        result.put("totalDepts", service.count());
        result.put("totalUsers", sysUserService.count());
        return R.success(result);
    }
}
