package cn.jfspeed.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.jfspeed.system.entity.SysLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author jffast
 */
@Mapper
public interface SysLogMapper extends BaseMapper<SysLog> {

    @Select("SELECT DISTINCT title FROM sys_log WHERE title IS NOT NULL AND title != '' ORDER BY title")
    List<String> selectTitleList();
}
