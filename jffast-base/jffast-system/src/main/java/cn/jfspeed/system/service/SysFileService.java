package cn.jfspeed.system.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import cn.jfspeed.system.domain.dto.SysFileQueryRequest;
import cn.jfspeed.common.data.base.BaseService;
import cn.jfspeed.common.core.util.page.PageRes;
import cn.jfspeed.common.data.util.page.PageUtil;
import cn.jfspeed.system.entity.SysFile;
import cn.jfspeed.system.mapper.SysFileMapper;
import org.springframework.stereotype.Service;

/**
 * 文件记录 服务实现
 *
 * @author jffast
 */
@Service
public class SysFileService extends BaseService<SysFileMapper, SysFile> {

    /**
     * 文件分页列表
     */
    public PageRes<SysFile> page(SysFileQueryRequest query) {
        LambdaQueryWrapper<SysFile> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StrUtil.isNotBlank(query.getFileName()), SysFile::getFileName, query.getFileName());
        queryWrapper.eq(StrUtil.isNotBlank(query.getBizType()), SysFile::getBizType, query.getBizType());
        queryWrapper.eq(StrUtil.isNotBlank(query.getStorageType()), SysFile::getStorageType, query.getStorageType());
        queryWrapper.orderByDesc(SysFile::getCreateTime);
        Page<SysFile> page = this.page(query.getPage(), queryWrapper);
        return PageUtil.resultPageMp(page);
    }
}
