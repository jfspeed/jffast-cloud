package cn.jfspeed.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.jfspeed.system.entity.SysUserDept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户部门关联 Mapper 接口
 *
 * @author jffast
 */
@Mapper
public interface SysUserDeptMapper extends BaseMapper<SysUserDept> {
    int insertBatch(@Param("list") List<SysUserDept> list);
}
