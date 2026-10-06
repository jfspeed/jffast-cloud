package cn.jfspeed.system.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import cn.jfspeed.system.entity.SysRoleDept;
import cn.jfspeed.system.mapper.SysRoleDeptMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 角色部门关联 服务实现*
 *
 * @author jffast
 */
@Service
public class SysRoleDeptService extends ServiceImpl<SysRoleDeptMapper, SysRoleDept> {

    public int insertBatch(List<SysRoleDept> list){
        return baseMapper.insertBatch(list);
    }
}
