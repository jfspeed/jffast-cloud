package cn.jfspeed.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.jfspeed.system.entity.SysTask;
import org.apache.ibatis.annotations.Mapper;

/**
 * 异步任务 Mapper 接口
 *
 * @author jffast
 */
@Mapper
public interface SysTaskMapper extends BaseMapper<SysTask> {

}
