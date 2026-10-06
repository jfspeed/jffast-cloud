package cn.jfspeed.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.jfspeed.system.entity.SysDept;
import io.lettuce.core.dynamic.annotation.Param;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

/**
 * 部门 Mapper 接口
 *
 * @author jffast
 */
@Mapper
public interface SysDeptMapper extends BaseMapper<SysDept> {

    List<SysDept> list(Map<String,Object> map);

    List<SysDept> ancestorListById(@Param("deptId") Long deptId);

    List<SysDept> childList(@Param("parentId") Long parentId);
}
