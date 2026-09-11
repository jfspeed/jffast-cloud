package io.github.jpfast.system.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.github.jpfast.system.domain.dto.SysLogQueryRequest;
import io.github.jpfast.common.data.base.BaseService;
import io.github.jpfast.common.core.util.page.PageRes;
import io.github.jpfast.common.core.util.page.PageReq;
import io.github.jpfast.common.data.util.page.PageUtil;
import io.github.jpfast.system.entity.SysLog;
import io.github.jpfast.system.entity.SysUser;
import io.github.jpfast.system.mapper.SysLogMapper;
import io.github.jpfast.system.mapper.SysUserMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;


@Service
public class SysLogService extends BaseService<SysLogMapper, SysLog>{

    @Resource
    private SysUserMapper sysUserMapper;

    public PageRes<SysLog> page(SysLogQueryRequest sysLog, PageReq pageQuery){
        LambdaQueryWrapper<SysLog> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StrUtil.isNotBlank(sysLog.getTitle()),SysLog::getTitle,sysLog.getTitle());
        if (StrUtil.isNotBlank(sysLog.getCreateByName())) {
            LambdaQueryWrapper<SysUser> userQuery = new LambdaQueryWrapper<>();
            userQuery.like(SysUser::getUserName, sysLog.getCreateByName());
            userQuery.select(SysUser::getId);
            List<SysUser> users = sysUserMapper.selectList(userQuery);
            if (users.isEmpty()) {
                queryWrapper.eq(SysLog::getCreateBy, -1);
            } else {
                queryWrapper.in(SysLog::getCreateBy, users.stream().map(SysUser::getId).toList());
            }
        }
        queryWrapper.like(StrUtil.isNotBlank(sysLog.getIp()),SysLog::getIp,sysLog.getIp());
        queryWrapper.eq(StrUtil.isNotBlank(sysLog.getState()),SysLog::getState,sysLog.getState());
        queryWrapper.eq(StrUtil.isNotBlank(sysLog.getLevel()),SysLog::getLevel,sysLog.getLevel());
        queryWrapper.like(StrUtil.isNotBlank(sysLog.getRequestUri()),SysLog::getRequestUri,sysLog.getRequestUri());
        queryWrapper.le(StrUtil.isNotBlank(sysLog.getEndTime()),SysLog::getCreateTime,sysLog.getEndTime());
        queryWrapper.ge(StrUtil.isNotBlank(sysLog.getStartTime()),SysLog::getCreateTime,sysLog.getStartTime());

        queryWrapper.orderByDesc(SysLog::getCreateTime);
        return PageUtil.resultPageMp(baseMapper.selectPage(pageQuery.getPage(),queryWrapper));
    }

    public List<String> titleList(){
        return baseMapper.selectTitleList();
    }

    /**
     * 清理指定天数前的日志
     */
    public int cleanLogs(int days) {
        LocalDateTime before = LocalDateTime.now().minusDays(days);
        return baseMapper.delete(new LambdaQueryWrapper<SysLog>()
                .lt(SysLog::getCreateTime, before));
    }
}
