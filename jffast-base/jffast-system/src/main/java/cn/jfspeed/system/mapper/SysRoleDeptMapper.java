package cn.jfspeed.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.jfspeed.system.entity.SysRoleDept;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 角色部门关联 Mapper 接口（废弃）
 *
 * @author jffast
 */
@Mapper
public interface SysRoleDeptMapper extends BaseMapper<SysRoleDept> {
    int insertBatch(List<SysRoleDept> list);
}
