package cn.jfspeed.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.jfspeed.system.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户角色关联 Mapper 接口
 *
 * @author jffast
 */
@Mapper
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {
    int insertBatch(@Param("list") List<SysUserRole> list);
}
