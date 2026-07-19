package io.github.jpfast.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.github.jpfast.system.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户角色关联 Mapper 接口
 */
@Mapper
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {
    int insertBatch(@Param("list") List<SysUserRole> list);
}
