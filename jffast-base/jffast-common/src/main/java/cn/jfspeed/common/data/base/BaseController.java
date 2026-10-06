package cn.jfspeed.common.data.base;

import cn.jfspeed.common.core.base.BaseEmptyEntity;
import cn.jfspeed.common.security.util.LoginUtil;
import cn.jfspeed.common.security.domain.dto.LoginUser;
import com.baomidou.mybatisplus.extension.service.IService;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * @author jffast
 */
public abstract class BaseController<S extends IService<E>, E extends BaseEmptyEntity> {

    @Autowired
    protected S service;

    public LoginUser getLoginUser() {
        return LoginUtil.getLoginUser();
    }

    public Long loginId() {
        LoginUser user = getLoginUser();
        return user != null ? user.getId() : null;
    }
}
