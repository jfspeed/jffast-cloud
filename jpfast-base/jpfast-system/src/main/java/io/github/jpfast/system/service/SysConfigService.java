package io.github.jpfast.system.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.github.jpfast.common.data.base.BaseService;
import io.github.jpfast.common.core.util.page.PageRes;
import io.github.jpfast.common.data.util.page.PageUtil;
import io.github.jpfast.system.entity.SysConfig;
import io.github.jpfast.system.mapper.SysConfigMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 系统参数配置 服务实现
 */
@Slf4j
@Service
public class SysConfigService extends BaseService<SysConfigMapper, SysConfig> {

    /**
     * 配置缓存：configKey -> configValue
     */
    private static final Map<String, String> CONFIG_CACHE = new ConcurrentHashMap<>();

    /**
     * 初始化时加载所有配置到缓存
     */
    @PostConstruct
    public void init() {
        refreshCache();
        log.info("系统配置缓存初始化完成，共加载 {} 条配置", CONFIG_CACHE.size());
    }

    /**
     * 刷新配置缓存
     */
    public void refreshCache() {
        CONFIG_CACHE.clear();
        List<SysConfig> configs = list();
        for (SysConfig config : configs) {
            if (StrUtil.isNotBlank(config.getConfigKey()) && StrUtil.isNotBlank(config.getConfigValue())) {
                CONFIG_CACHE.put(config.getConfigKey(), config.getConfigValue());
            }
        }
    }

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
     * 根据参数键名获取参数键值（优先从缓存读取）
     */
    public String getConfigValue(String configKey) {
        if (StrUtil.isBlank(configKey)) {
            return null;
        }
        // 先从缓存读取
        String cachedValue = CONFIG_CACHE.get(configKey);
        if (cachedValue != null) {
            return cachedValue;
        }
        // 缓存未命中，从数据库读取
        LambdaQueryWrapper<SysConfig> query = new LambdaQueryWrapper<>();
        query.eq(SysConfig::getConfigKey, configKey).last("limit 1");
        SysConfig config = baseMapper.selectOne(query);
        return config != null ? config.getConfigValue() : null;
    }

    /**
     * 新增配置后刷新缓存
     */
    @Override
    public boolean save(SysConfig entity) {
        boolean result = super.save(entity);
        if (result && StrUtil.isNotBlank(entity.getConfigKey())) {
            CONFIG_CACHE.put(entity.getConfigKey(), entity.getConfigValue());
        }
        return result;
    }

    /**
     * 修改配置后刷新缓存
     */
    @Override
    public boolean updateById(SysConfig entity) {
        boolean result = super.updateById(entity);
        if (result && StrUtil.isNotBlank(entity.getConfigKey())) {
            CONFIG_CACHE.put(entity.getConfigKey(), entity.getConfigValue());
        }
        return result;
    }

    /**
     * 删除配置后刷新缓存
     */
    @Override
    public boolean removeById(java.io.Serializable id) {
        SysConfig config = getById(id);
        boolean result = super.removeById(id);
        if (result && config != null && StrUtil.isNotBlank(config.getConfigKey())) {
            CONFIG_CACHE.remove(config.getConfigKey());
        }
        return result;
    }
}
