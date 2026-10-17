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


import com.rnkrsoft.bopomofo4j.Bopomofo4j;
import cn.hutool.core.util.StrUtil;
import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.jfspeed.common.core.util.IdUtils;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.extra.pinyin.PinyinUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import cn.jfspeed.common.core.base.BaseConstant;
import cn.jfspeed.common.data.base.BaseController;
import cn.jfspeed.common.core.util.page.PageReq;
import cn.jfspeed.common.core.util.page.PageRes;
import cn.jfspeed.system.domain.dto.SysRoleRequest;
import cn.jfspeed.system.entity.SysRole;
import cn.jfspeed.system.entity.SysUser;
import cn.jfspeed.system.service.SysMenuService;
import cn.jfspeed.system.service.SysRoleService;
import cn.jfspeed.system.service.SysUserService;
import cn.jfspeed.log.annotation.SLog;
import cn.jfspeed.security.annotation.DistributedLock;
import cn.jfspeed.security.annotation.Idempotent;
import cn.jfspeed.security.annotation.RateLimit;
import cn.jfspeed.common.web.domain.dto.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.Map;

/**
 * @author jffast
 */
@RestController
@RequestMapping("/sys/role")
@Tag(name = "角色管理")
public class SysRoleController extends BaseController<SysRoleService,SysRole> {

    static {
        // Bopomofo4j 默认是「沙盒模式」（运行期连 Maven 中心下最新 jar——不符合
        // 离线/内网边界）；框架强制本地引擎。此调用需在 PinyinUtil 首次建引擎单例
        // 之前，类加载早于任何 HTTP 调用，所以放静态块。
        Bopomofo4j.local();
    }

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
    public R createDictCode(String dictName) {
        // hutool 的拼音引擎（TinyPinyin/pinyin4j/Bopomofo4j）对部分输入会返回 null
        //     （如 /sys/role/createDictCode 在 2026-10-17 实测），这里降级为「去掉非 ASCII
        //     字符」的确定性兜底，绝不 500。
        // 真实调用方传的是 dictName（字典/角色共用一个「生成代号」端点）；
        // 历史缺陷：参数名写成 roleName，Spring 永远绑不上 -> 历史上 500（NPE）。
        String first = PinyinUtil.getFirstLetter(dictName, "");
        String roleKey;
        if (first == null || first.isBlank()) {
            StringBuilder sb = new StringBuilder();
            for (char c : StrUtil.nullToEmpty(dictName).toCharArray()) {
                if (c < 128 && Character.isLetterOrDigit(c)) {
                    sb.append(c);
                }
            }
            roleKey = sb.toString();
        } else {
            roleKey = first.toUpperCase();
        }
        return R.success(roleKey);
    }

    @SLog(title = "新增角色")
    @PostMapping("/create")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:role:add")
    @RateLimit(value = "default")
    @Idempotent(expire = 5)
    @Operation(summary = "新增角色")
    public R insert(@RequestBody @Valid SysRoleRequest req) {
        SysRole role = BeanUtil.copyProperties(req, SysRole.class);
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
    @DistributedLock(key = "'role:' + #req.id", expireTime = 10000)
    @Idempotent(expire = 5)
    @Operation(summary = "修改角色")
    public R update(@RequestBody @Valid SysRoleRequest req) {
        SysRole role = BeanUtil.copyProperties(req, SysRole.class);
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
