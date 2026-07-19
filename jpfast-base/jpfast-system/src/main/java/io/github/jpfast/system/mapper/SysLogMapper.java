package io.github.jpfast.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.github.jpfast.system.entity.SysLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysLogMapper extends BaseMapper<SysLog> {

    @Select("SELECT DISTINCT title FROM sys_log WHERE title IS NOT NULL AND title != '' ORDER BY title")
    List<String> selectTitleList();
}
