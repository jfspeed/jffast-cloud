package io.github.jpfast.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.github.jpfast.system.entity.SysUserDept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户部门关联 Mapper 接口
 */
@Mapper
public interface SysUserDeptMapper extends BaseMapper<SysUserDept> {
    int insertBatch(@Param("list") List<SysUserDept> list);
}
