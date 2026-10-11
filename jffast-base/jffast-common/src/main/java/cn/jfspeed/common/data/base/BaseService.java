package cn.jfspeed.common.data.base;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import cn.jfspeed.common.core.base.BaseEmptyEntity;
import cn.jfspeed.common.security.domain.dto.LoginUser;
import cn.jfspeed.common.data.util.BaseUtil;
import cn.jfspeed.common.security.util.LoginUtil;

/**
 * @author jffast
 */
public abstract class BaseService<M extends BaseMapper<E>, E extends BaseEmptyEntity> extends ServiceImpl<M, E> {

    public LoginUser getLoginUser() {
        return LoginUtil.getLoginUser();
    }

    public Long loginId() {
        LoginUser user = getLoginUser();
        return user != null ? user.getId() : null;
    }

    public String queryApplyScope(String fieldName, String self, boolean isId) {
        LoginUser user = getLoginUser();
        if (user != null && user.getDataScope() != null) {
            return BaseUtil.setQueryApplyScope(user.getDataScope(), fieldName, self, isId);
        }
        return null;
    }
}
