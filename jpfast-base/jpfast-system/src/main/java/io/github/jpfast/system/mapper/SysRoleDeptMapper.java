package io.github.jpfast.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.github.jpfast.system.entity.SysRoleDept;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 角色部门关联 Mapper 接口（废弃）
 */
@Mapper
public interface SysRoleDeptMapper extends BaseMapper<SysRoleDept> {
    int insertBatch(List<SysRoleDept> list);
}
