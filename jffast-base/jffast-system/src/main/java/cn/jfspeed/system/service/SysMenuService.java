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

import cn.hutool.core.util.StrUtil;
import cn.jfspeed.redis.util.RedisUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import cn.jfspeed.system.domain.dto.SysMenuRequest;
import cn.jfspeed.common.core.base.BaseConstant;
import cn.jfspeed.common.data.base.BaseService;
import cn.jfspeed.system.entity.SysMenu;
import cn.jfspeed.system.entity.SysRoleMenu;
import cn.jfspeed.system.mapper.SysMenuMapper;
import cn.jfspeed.system.mapper.SysRoleMenuMapper;
import cn.jfspeed.common.web.domain.dto.R;
import cn.jfspeed.common.core.util.TreeUtil;
import cn.jfspeed.system.domain.dto.MetaVo;
import cn.jfspeed.system.domain.dto.RouterVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.util.*;

/**
 * @author jffast
 */
@Service
public class SysMenuService extends BaseService<SysMenuMapper, SysMenu>{

    @Resource
    private SysRoleMenuService sysRoleMenuService;
    @Resource
    private SysRoleMenuMapper sysRoleMenuMapper;

    public List<SysMenu> selectPermsByRoleId(Map<String,Object> map){
        return baseMapper.selectPermsByRoleId(map);
    }

    public List<SysMenu> selectMenuList(Map<String,Object> map) {
        List<SysMenu> menuList = null;
        Object idObj = map.get("id");
        if (idObj == null || StrUtil.isEmpty(idObj.toString())){
            QueryWrapper<SysMenu> queryWrapper = new QueryWrapper<>();
            if (StrUtil.isNotBlank((String)map.get("name"))) {
                queryWrapper.like("name", map.get("name"));
            }
            if (StrUtil.isNotBlank((String)map.get("state"))) {
                queryWrapper.eq("state", map.get("state"));
            }
            queryWrapper.orderByAsc("parent_id,sort");
            menuList = baseMapper.selectList(queryWrapper);
        }else {
            menuList = baseMapper.selectMenuListByRoleId(map);
        }
        return menuList;
    }

    public List<SysMenu> selectMenuListFullPath(Map<String,Object> map) {
        List<SysMenu> menuList = null;
        Object idObj = map.get("id");
        if (idObj == null || StrUtil.isEmpty(idObj.toString())){
            QueryWrapper<SysMenu> queryWrapper = new QueryWrapper<>();
            if (StrUtil.isNotBlank((String)map.get("name"))) {
                queryWrapper.like("name", map.get("name"));
            }
            if (StrUtil.isNotBlank((String)map.get("state"))) {
                queryWrapper.eq("state", map.get("state"));
            }
            queryWrapper.orderByAsc("parent_id,sort");
            menuList = baseMapper.selectList(queryWrapper);
        }else {
            menuList = baseMapper.selectMenuListByRoleId(map);
        }
        return menuList;
    }

    public List<SysMenu> selectMenuTreeByRoleId(Map<String,Object> map) {
        List<SysMenu> menus = baseMapper.selectMenuTreeByRoleId(map);
        return TreeUtil.buildTreeIsRoot(menus,BaseConstant.PARENT_ID);
    }

    public List<RouterVo> buildMenus(List<SysMenu> menus) {
        List<RouterVo> routers = new LinkedList<>();
        for (SysMenu menu : menus) {
            RouterVo router = new RouterVo();
            router.setHidden(menu.getVisible());
            router.setName(StrUtil.upperFirst(menu.getPath()));
            router.setPath(getRouterPath(menu));
            router.setComponent(menu.getUrl());
            MetaVo meta = new MetaVo(menu.getName(), menu.getIcon(), menu.getActiveMenu());
            meta.setOrderNo(menu.getSort());
            meta.setHidden(menu.getVisible() != null && menu.getVisible());
            router.setMeta(meta);
            List<SysMenu> cMenus = menu.getChildren();
            if (cMenus != null && !cMenus.isEmpty() && "M".equals(menu.getType())) {
                router.setAlwaysShow(true);
                router.setRedirect("noRedirect");
                router.setChildren(buildMenus(cMenus));
            }else if ("C".equals(menu.getType()) && BaseConstant.PARENT_ID.equals(menu.getParentId())){
                List<RouterVo> childrenList = new ArrayList<>();
                RouterVo children = new RouterVo();
                children.setName(StrUtil.upperFirst(menu.getPath()));
                children.setPath(menu.getPath());
                children.setComponent(menu.getUrl());
                MetaVo childMeta = new MetaVo(menu.getName(), menu.getIcon(), menu.getActiveMenu());
                childMeta.setOrderNo(menu.getSort());
                children.setMeta(childMeta);
                childrenList.add(children);
                router.setChildren(childrenList);
            }
            routers.add(router);
        }
        return routers;
    }

    public boolean hasChildByMenuId(Long id) {
        QueryWrapper<SysMenu> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("parent_id",id);
        long result = baseMapper.selectCount(queryWrapper);
        return result > 0 ? true : false;
    }

    public boolean checkMenuExistRole(Long id) {
        QueryWrapper<SysRoleMenu> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("menu_id",id);
        long result = sysRoleMenuMapper.selectCount(queryWrapper);
        return result > 0 ? true : false;
    }

    public boolean checkMenuNameUnique(SysMenu menu) {
        QueryWrapper<SysMenu> queryWrapper = new QueryWrapper<>();
        Long id = menu.getId()!=null ? menu.getId() : -1L;
        queryWrapper.eq("name",menu.getName());
        queryWrapper.eq("parent_id",menu.getParentId());
        SysMenu info = baseMapper.selectOne(queryWrapper);
        if (info != null && !info.getId().equals(id)) {
            return true;
        }
        return false;
    }

    public boolean checkMenuName(SysMenu menu) {
        return checkMenuNameUnique(menu);
    }

    public boolean checkMenuPathUnique(SysMenu menu) {
        QueryWrapper<SysMenu> queryWrapper = new QueryWrapper<>();
        Long id = menu.getId() != null ? menu.getId() : -1L;
        queryWrapper.eq("path", menu.getPath());
        SysMenu info = baseMapper.selectOne(queryWrapper);
        if (info != null && !info.getId().equals(id)) {
            return true;
        }
        return false;
    }

    public List<Long> selectIdListByRoleId(Map<String,Object> map){
        List<Long> idList = new ArrayList<>();
        List<SysMenu> menus = selectPermsByRoleId(map);
        for (SysMenu m : menus) {
            idList.add(m.getId());
        }
        return idList;
    }

    public List<Long> selectIdListByRoleId(Long roleId){
        Map<String,Object> map = new HashMap<>();
        map.put("id", roleId);
        return selectIdListByRoleId(map);
    }

    public String getRouterPath(SysMenu menu) {
        String routerPath = menu.getPath();
        if ("M".equals(menu.getType())) {
            if (!BaseConstant.PARENT_VIEW.equals(menu.getUrl())){
                routerPath = "/" + menu.getPath();
            }
        }else if ("C".equals(menu.getType()) && BaseConstant.PARENT_ID.equals(menu.getParentId())){
            routerPath = "/";
        }
        return routerPath;
    }

    public void updateRolePerm(Long roleId){
        List<String> permList  = sysRoleMenuService.listAllBtnPerm(roleId);
        RedisUtil.hset(BaseConstant.CACHE_ROLE_PERM_LIST,roleId+"",permList);

        List<Long> menuids = sysRoleMenuService.listAllMenuIdList(roleId);
        RedisUtil.hset(BaseConstant.CACHE_ALL_MENU_ID_LIST,roleId+"",menuids);
    }

    public void updatePerm(String oldPerm,String newPerm){
        Map<String, Object> map = RedisUtil.hmget(BaseConstant.CACHE_ROLE_PERM_LIST);
        for (String key : map.keySet()) {
            List<String> permList = (List<String>) map.get(key);
            int index = permList.indexOf(oldPerm);
            if (index != -1){
                permList.set(index,newPerm);
            }
        }
        RedisUtil.hmset(BaseConstant.CACHE_ROLE_PERM_LIST,map);
    }

    public void deleteRolePerm(Long roleId){
        // 写入端(L200)用 `roleId + ""` 的 String 形式；用 Long 直接当 key 会
        // 被 StringRedisSerializer 拒(ClassCastException)并让整个删除接口 500
        //（2026-10-17 浏览器实测回归：删除角色弹「服务器繁忙」且行不消失）。
        RedisUtil.hdel(BaseConstant.CACHE_ROLE_PERM_LIST, String.valueOf(roleId));
    }

    @Transactional(rollbackFor = Exception.class)
    public R changeMenuSort(SysMenuRequest menu){
        SysMenu menuA = this.getById(menu.getMenuIdA());
        SysMenu menuB = this.getById(menu.getMenuIdB());
        if (menuA == null || menuB == null) {
            return R.error("菜单不存在");
        }
        Integer sortA = menuA.getSort();
        menuA.setSort(menuB.getSort());
        menuB.setSort(sortA);
        this.updateById(menuA);
        this.updateById(menuB);
        return R.success();
    }

}
