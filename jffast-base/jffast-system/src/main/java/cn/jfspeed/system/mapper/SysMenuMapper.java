package cn.jfspeed.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.jfspeed.system.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

/**
 * 菜单权限表 Mapper 接口
 *
 * @author jffast
 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    List<SysMenu> selectPermsByRoleId(Map<String,Object> params);

    List<SysMenu> selectMenuListByRoleId(Map<String,Object> params);
    List<SysMenu> selectMenuListByPermList(Map<String,Object> params);

    List<SysMenu> selectMenuTreeByRoleId(Map<String,Object> params);
    Integer maxSort();
}
