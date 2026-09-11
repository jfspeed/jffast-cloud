package io.github.jpfast.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import cn.hutool.core.util.StrUtil;
import io.github.jpfast.common.data.base.BaseService;
import io.github.jpfast.common.core.util.page.PageReq;
import io.github.jpfast.common.core.util.page.PageRes;
import io.github.jpfast.common.data.util.page.PageUtil;
import io.github.jpfast.system.entity.SysNotificationTemplateGroup;
import io.github.jpfast.system.mapper.SysNotificationTemplateGroupMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 通知模板分组服务
 */
@Service
public class SysNotificationTemplateGroupService extends BaseService<SysNotificationTemplateGroupMapper, SysNotificationTemplateGroup> {

    /**
     * 查询所有启用的分组
     */
    public List<SysNotificationTemplateGroup> listEnabled() {
        return list(new LambdaQueryWrapper<SysNotificationTemplateGroup>()
                .eq(SysNotificationTemplateGroup::getStatus, 1)
                .orderByAsc(SysNotificationTemplateGroup::getSort));
    }

    /**
     * 分页查询分组
     */
    public PageRes<SysNotificationTemplateGroup> page(SysNotificationTemplateGroup param, PageReq pageReq) {
        LambdaQueryWrapper<SysNotificationTemplateGroup> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StrUtil.isNotBlank(param.getName()), SysNotificationTemplateGroup::getName, param.getName());
        queryWrapper.eq(param.getStatus() != null, SysNotificationTemplateGroup::getStatus, param.getStatus());
        queryWrapper.orderByAsc(SysNotificationTemplateGroup::getSort);
        return PageUtil.resultPageMp(baseMapper.selectPage(pageReq.getPage(), queryWrapper));
    }
}
