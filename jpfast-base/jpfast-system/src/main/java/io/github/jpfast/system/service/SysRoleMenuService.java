package io.github.jpfast.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.github.jpfast.redis.util.RedisUtil;
import io.github.jpfast.system.domain.dto.SysRoleMenuResponse;
import io.github.jpfast.system.entity.SysRoleMenu;
import io.github.jpfast.system.mapper.SysRoleMenuMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 角色菜单关联 服务实现*
 */
@Slf4j
@Service
public class SysRoleMenuService extends ServiceImpl<SysRoleMenuMapper, SysRoleMenu> {

    private static final String CACHE_ROLE_PERMS = "jpfast:role:perms:";
    private static final long CACHE_TTL = 3600;

    public int insertBatch(List<SysRoleMenu> list){
        return baseMapper.insertBatch(list);
    }

    public List<SysRoleMenu> listAll(){
        return baseMapper.listAll();
    }

    /**
     * 获取角色按钮权限（带缓存）
     */
    public List<String> listAllBtnPerm(Long roleId){
        String cacheKey = CACHE_ROLE_PERMS + roleId;
        Object cached = RedisUtil.get(cacheKey);
        if (cached instanceof List) {
            @SuppressWarnings("unchecked")
            List<String> cachedPerms = (List<String>) cached;
            return cachedPerms;
        }

        List<SysRoleMenuResponse> sysRoleMenuDTOS = baseMapper.listAllBtnPerm(roleId);
        List<String> perms = sysRoleMenuDTOS.stream().map(SysRoleMenuResponse::getPerms).collect(Collectors.toList());
        RedisUtil.set(cacheKey, perms, CACHE_TTL);
        return perms;
    }

    public List<Long> listAllMenuIdList(Long roleId){
        LambdaQueryWrapper<SysRoleMenu> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysRoleMenu::getRoleId, roleId);
        List<SysRoleMenu> sysRoleMenus = baseMapper.selectList(wrapper);

        List<Long> menuIds = sysRoleMenus.stream().map(SysRoleMenu::getMenuId).collect(Collectors.toList());

        return menuIds;
    }

    /**
     * 清除角色权限缓存
     */
    public void clearRolePermsCache(Long roleId) {
        RedisUtil.del(CACHE_ROLE_PERMS + roleId);
    }

    /**
     * 清除所有角色权限缓存
     */
    public void clearAllRolePermsCache() {
        String[] keys = RedisUtil.allKey(CACHE_ROLE_PERMS + "*");
        if (keys != null && keys.length > 0) {
            RedisUtil.del(keys);
        }
    }

    @Override
    public boolean save(SysRoleMenu entity) {
        boolean result = super.save(entity);
        if (result && entity.getRoleId() != null) {
            clearRolePermsCache(entity.getRoleId());
        }
        return result;
    }

    @Override
    public boolean removeById(java.io.Serializable id) {
        SysRoleMenu roleMenu = getById(id);
        boolean result = super.removeById(id);
        if (result && roleMenu != null && roleMenu.getRoleId() != null) {
            clearRolePermsCache(roleMenu.getRoleId());
        }
        return result;
    }
}
