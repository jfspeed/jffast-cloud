package io.github.jpfast.system.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.github.jpfast.system.entity.SysRoleDept;
import io.github.jpfast.system.mapper.SysRoleDeptMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 角色部门关联 服务实现*
 */
@Service
public class SysRoleDeptService extends ServiceImpl<SysRoleDeptMapper, SysRoleDept> {

    public int insertBatch(List<SysRoleDept> list){
        return baseMapper.insertBatch(list);
    }
}
