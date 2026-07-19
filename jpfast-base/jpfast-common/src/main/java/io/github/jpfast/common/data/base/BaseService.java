package io.github.jpfast.common.data.base;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.github.jpfast.common.core.base.BaseEmptyEntity;
import io.github.jpfast.common.security.domain.dto.LoginUser;
import io.github.jpfast.common.data.util.BaseUtil;
import io.github.jpfast.common.security.util.LoginUtil;

import java.util.Map;

public abstract class BaseService<M extends BaseMapper<E>, E extends BaseEmptyEntity> extends ServiceImpl<M, E> {

    public LoginUser getLoginUser() {
        return LoginUtil.getLoginUser();
    }

    public Long loginId() {
        LoginUser user = getLoginUser();
        return user != null ? user.getId() : null;
    }

    /**
     * @deprecated 请使用 @DataPermission 注解替代，由 DataPermissionAspect 自动处理
     */
    @Deprecated
    public void sysParams(Map<String, Object> map) {
        BaseUtil.removeNullValue(map);
        LoginUser user = getLoginUser();
        if (user != null && user.getDataScope() != null) {
            map.putAll(user.getDataScope());
        }
    }

    /**
     * @deprecated 请使用 @DataPermission 注解替代，由 DataPermissionAspect 自动处理
     */
    @Deprecated
    public void sysParams(Map<String, Object> map, String fieldName, String createBy, boolean isId) {
        sysParams(map);
        String sqlStr = queryApplyScope(fieldName, createBy, isId);
        if (StrUtil.isNotBlank(sqlStr)) {
            map.put("dataScope", sqlStr);
        }
    }

    public String queryApplyScope(String fieldName, String self, boolean isId) {
        LoginUser user = getLoginUser();
        if (user != null && user.getDataScope() != null) {
            return BaseUtil.setQueryApplyScope(user.getDataScope(), fieldName, self, isId);
        }
        return null;
    }
}
