package io.github.jpfast.system.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.github.jpfast.common.data.base.BaseService;
import io.github.jpfast.common.core.util.page.PageRes;
import io.github.jpfast.common.data.util.page.PageUtil;
import io.github.jpfast.system.entity.SysConfig;
import io.github.jpfast.system.mapper.SysConfigMapper;
import org.springframework.stereotype.Service;

/**
 * 系统参数配置 服务实现
 */
@Service
public class SysConfigService extends BaseService<SysConfigMapper, SysConfig> {

    /**
     * 分页查询参数配置
     */
    public PageRes<SysConfig> page(Integer pageNo, Integer pageSize, String configName, String configKey) {
        LambdaQueryWrapper<SysConfig> query = new LambdaQueryWrapper<>();
        query.like(StrUtil.isNotBlank(configName), SysConfig::getConfigName, configName);
        query.like(StrUtil.isNotBlank(configKey), SysConfig::getConfigKey, configKey);
        query.orderByAsc(SysConfig::getSystemBuiltin).orderByDesc(SysConfig::getCreateTime);
        Page<SysConfig> page = this.page(new Page<>(pageNo, pageSize), query);
        return PageUtil.resultPageMp(page);
    }

    /**
     * 判断参数键名是否已存在
     */
    public boolean hasConfigKey(String configKey, Long id) {
        LambdaQueryWrapper<SysConfig> query = new LambdaQueryWrapper<>();
        query.eq(SysConfig::getConfigKey, configKey);
        query.ne(id != null, SysConfig::getId, id);
        return baseMapper.selectCount(query) > 0;
    }

    /**
     * 根据参数键名获取参数键值（运行时读取）
     */
    public String getConfigValue(String configKey) {
        if (StrUtil.isBlank(configKey)) {
            return null;
        }
        LambdaQueryWrapper<SysConfig> query = new LambdaQueryWrapper<>();
        query.eq(SysConfig::getConfigKey, configKey).last("limit 1");
        SysConfig config = baseMapper.selectOne(query);
        return config != null ? config.getConfigValue() : null;
    }
}
