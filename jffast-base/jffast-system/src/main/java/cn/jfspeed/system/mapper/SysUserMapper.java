package cn.jfspeed.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.jfspeed.system.entity.SysUser;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 用户信息 Mapper 接口
 *
 * @author jffast
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    SysUser getById(Map<String,Object> params);

    IPage<SysUser> page(Page page, @Param("params") Map<String, Object> params);
}
