package io.github.jpfast.common.data.base;

import io.github.jpfast.common.core.base.BaseEmptyEntity;
import io.github.jpfast.common.security.util.LoginUtil;
import io.github.jpfast.common.security.domain.dto.LoginUser;
import com.baomidou.mybatisplus.extension.service.IService;
import org.springframework.beans.factory.annotation.Autowired;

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
