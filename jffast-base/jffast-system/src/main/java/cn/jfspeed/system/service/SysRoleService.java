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
package cn.jfspeed.system.service;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.transaction.annotation.Transactional;
import cn.jfspeed.common.core.base.BaseConstant;
import cn.jfspeed.common.data.base.BaseService;
import cn.jfspeed.common.core.util.page.PageReq;
import cn.jfspeed.common.core.util.page.PageRes;
import cn.jfspeed.common.data.util.page.PageUtil;
import cn.jfspeed.system.entity.SysMenu;
import cn.jfspeed.system.entity.SysRole;
import cn.jfspeed.system.entity.SysRoleDept;
import cn.jfspeed.system.entity.SysRoleMenu;
import cn.jfspeed.system.mapper.SysRoleMapper;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 角色信息服务实现类
 *
 * @author jffast
 */
@Service
public class SysRoleService extends BaseService<SysRoleMapper, SysRole>{

    @Resource
    private SysMenuService sysMenuService;
    @Resource
    private SysRoleMenuService sysRoleMenuService;
    @Resource
    private SysRoleDeptService sysRoleDeptService;

    /**
     * 角色分页列表
     */
    public PageRes<SysRole> page(Map<String,String> query, PageReq pageReq) {
        LambdaQueryWrapper<SysRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StrUtil.isNotBlank(query.get("roleName")),SysRole::getRoleName, query.get("roleName"));
        queryWrapper.like(StrUtil.isNotBlank(query.get("roleKey")),SysRole::getRoleKey, query.get("roleKey"));
        queryWrapper.orderByDesc(SysRole::getCreateTime);
        return PageUtil.resultPageMp(baseMapper.selectPage(pageReq.getPage(),queryWrapper));
    }

    /**
     * 获取角色id，根据角色名称
     */
    public Long getIdByRoleName(String roleName){
        QueryWrapper<SysRole> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("role_name", roleName);
        SysRole role = baseMapper.selectOne(queryWrapper);
        if (role != null){
            return role.getId();
        }
        return null;
    }

    /**
     * 根据多个id查询角色
     */
    public List<SysRole> getByIds(List<Long> ids){
        if (ids == null || ids.isEmpty()) {
            return new ArrayList<>();
        }
        QueryWrapper<SysRole> query = new QueryWrapper<>();
        query.in("id", ids);
        query.select("id,role_key,role_name,data_scope");
        return baseMapper.selectList(query);
    }

    /**
     * 生成id（数字，从小到大生成）
     * 普通用户角色id默认是最大的
     */
    public Long createId(){
        // 先将普通用户角色的id查出来
        QueryWrapper<SysRole> query = new QueryWrapper<>();
        query.eq("role_key", BaseConstant.ROLE_COMMON);
        SysRole commonRole = baseMapper.selectOne(query);
        if (commonRole == null) {
            throw new cn.jfspeed.common.core.exception.BusinessException("普通用户角色不存在，请检查初始化数据");
        }
        Long ptyhId = commonRole.getId();
        QueryWrapper<SysRole> query1 = new QueryWrapper<>();
        query1.ne("id",ptyhId); // 排除普通用户
        query1.select("id");
        query1.orderByDesc("id"); // id倒序排序
        query1.last("limit 1"); // 取id最大的那一条
        SysRole maxRole = baseMapper.selectOne(query1);
        Long id = maxRole != null ? maxRole.getId() : ptyhId;
        Long createId = id+1;
        if (ptyhId.equals(createId)){
            createId = id+1;
        }
        return createId;
    }

    /**
     * 校验角色名称和角色代码是否唯一
     * @return 返回冲突信息，null表示无冲突
     */
    public String checkRoleNameAndKey(String roleName, String roleKey,Long id) {
        if (StrUtil.isBlank(roleName) && StrUtil.isBlank(roleKey)) {
            return null;
        }
        QueryWrapper<SysRole> queryWrapper = new QueryWrapper<>();
        if(StrUtil.isNotBlank(roleName) && StrUtil.isNotBlank(roleKey)) {
            queryWrapper.and(w -> w.eq("role_name", roleName).or().eq("role_key", roleKey));
        } else if (StrUtil.isNotBlank(roleName)) {
            queryWrapper.eq("role_name", roleName);
        } else {
            queryWrapper.eq("role_key", roleKey);
        }
        if (Objects.nonNull(id)){
            queryWrapper.ne("id", id);
        }
        List<SysRole> existList = baseMapper.selectList(queryWrapper);
        if (existList.isEmpty()) {
            return null;
        }
        for (SysRole r : existList) {
            if (roleName != null && roleName.equals(r.getRoleName())) {
                return "角色名称已存在";
            }
            if (roleKey != null && roleKey.equals(r.getRoleKey())) {
                return "角色代码已存在";
            }
        }
        return null;
    }

    /**
     * 新增角色菜单信息
     */
    public void insertRoleMenu(Long id, Long[] menuIds) {
        QueryWrapper<SysRoleMenu> queryWrapper = new QueryWrapper<>();
        queryWrapper.lambda().eq(SysRoleMenu::getRoleId,id);
        sysRoleMenuService.remove(queryWrapper);
        if (ArrayUtil.isNotEmpty(menuIds)) {
            Long[] fullMenuIds = fillMenuAncestors(menuIds);
            List<SysRoleMenu> list = new ArrayList<>();
            for (Long menuId : fullMenuIds) {
                list.add(new SysRoleMenu(id,menuId));
            }
            if (!list.isEmpty()){
                sysRoleMenuService.insertBatch(list);
            }
        }
    }

    private Long[] fillMenuAncestors(Long[] menuIds) {
        Set<Long> result = new HashSet<>();
        for (Long menuId : menuIds) {
            result.add(menuId);
        }
        for (Long menuId : menuIds) {
            Long currentId = menuId;
            while (currentId != null && !BaseConstant.PARENT_ID.equals(currentId)) {
                SysMenu menu = sysMenuService.getById(currentId);
                if (menu == null || menu.getParentId() == null || BaseConstant.PARENT_ID.equals(menu.getParentId())) {
                    break;
                }
                result.add(menu.getParentId());
                currentId = menu.getParentId();
            }
        }
        return result.toArray(new Long[0]);
    }

    /**
     * 新增角色部门信息
     */
    public void insertRoleDept(Long id, Long[] deptIds) {
        // 删除角色与部门关联
        QueryWrapper<SysRoleDept> queryWrapper = new QueryWrapper<>();
        queryWrapper.lambda().eq(SysRoleDept::getRoleId,id);
        sysRoleDeptService.remove(queryWrapper);
        List<SysRoleDept> list = new ArrayList<>();
        // 新增角色与部门关联
        for (Long deptId : deptIds) {
            list.add(new SysRoleDept(id,deptId));
        }
        if (!list.isEmpty()){
            sysRoleDeptService.insertBatch(list);
        }
    }


    /**
     * 保存角色，同时保存角色与菜单关联、角色与部门关联
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveRole(SysRole role){
        // 没有设置数据范围时，根据角色设置默认数据范围权限
        if (Objects.isNull(role.getDataScope())){
            switch (role.getRoleKey()){
                case BaseConstant.ROLE_SUPER_ADMIN:role.setDataScope(1); break;
                case BaseConstant.ROLE_ADMIN: role.setDataScope(2); break;
                case BaseConstant.ROLE_COMMON: role.setDataScope(4); break;
                default: role.setDataScope(3); break;
            }
        }
        this.saveOrUpdate(role); // 保存或更新角色信息
        // 保存角色与菜单关联
        this.insertRoleMenu(role.getId(),role.getMenuIds());
        // 当数据范围为自定义数据，并且选择了具体部门时，新增角色与部门关联
        if (role.getDataScope() == 5 && ArrayUtil.isNotEmpty(role.getDeptIds())){
            this.insertRoleDept(role.getId(),role.getDeptIds());
        } else {
            // 非自定义数据范围时清除旧的部门关联，避免脏数据
            QueryWrapper<SysRoleDept> queryWrapper = new QueryWrapper<>();
            queryWrapper.lambda().eq(SysRoleDept::getRoleId, role.getId());
            sysRoleDeptService.remove(queryWrapper);
        }
        sysMenuService.updateRolePerm(role.getId()); // 更新缓存中角色与菜单权限关联
    }

    /** 「生成代号」端点的确定性去重探测：role_key 是否已被占用。 */
    public boolean existsRoleCode(String roleKey, Long excludeId) {
        QueryWrapper<SysRole> qw = new QueryWrapper<>();
        qw.eq("role_key", roleKey);
        if (excludeId != null) {
            qw.ne("id", excludeId);
        }
        return baseMapper.selectCount(qw) > 0;
    }
}
