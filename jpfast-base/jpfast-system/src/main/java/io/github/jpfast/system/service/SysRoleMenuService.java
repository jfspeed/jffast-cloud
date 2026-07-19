package io.github.jpfast.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.github.jpfast.system.domain.dto.SysRoleMenuResponse;
import io.github.jpfast.system.entity.SysRoleMenu;
import io.github.jpfast.system.mapper.SysRoleMenuMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 角色菜单关联 服务实现*
 */
@Service
public class SysRoleMenuService extends ServiceImpl<SysRoleMenuMapper, SysRoleMenu> {

    public int insertBatch(List<SysRoleMenu> list){
        return baseMapper.insertBatch(list);
    }

    public List<SysRoleMenu> listAll(){
        return baseMapper.listAll();
    }
    //
    public List<String> listAllBtnPerm(Long roleId){
        List<SysRoleMenuResponse> sysRoleMenuDTOS = baseMapper.listAllBtnPerm(roleId);

        List<String> perms = sysRoleMenuDTOS.stream().map(SysRoleMenuResponse::getPerms).collect(Collectors.toList());

        return perms;
    }
    public List<Long> listAllMenuIdList(Long roleId){
        LambdaQueryWrapper<SysRoleMenu> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysRoleMenu::getRoleId, roleId);
        List<SysRoleMenu> sysRoleMenus = baseMapper.selectList(wrapper);

        List<Long> menuIds = sysRoleMenus.stream().map(SysRoleMenu::getMenuId).collect(Collectors.toList());

        return menuIds;
    }
}
