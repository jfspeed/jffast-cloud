package io.github.jpfast.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.github.jpfast.system.domain.dto.SysRoleMenuResponse;
import io.github.jpfast.system.entity.SysRoleMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 角色菜单关联 Mapper 接口
 */
@Mapper
public interface SysRoleMenuMapper extends BaseMapper<SysRoleMenu> {
    int insertBatch(List<SysRoleMenu> list);

    List<SysRoleMenu> listAll();

    /**
     * 如果是报表的组件那么perms保存的就是组件的id
     * 如果是菜单表的按钮权限就是菜单表的perms
     * @param roleId
     * @return
     */
    List<SysRoleMenuResponse> listAllBtnPerm(@Param("roleId") Long roleId);
}
