package cn.jfspeed.security.config;

import cn.dev33.satoken.stp.StpInterface;
import cn.jfspeed.common.security.util.LoginUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * @author jffast
 */
public class SaTokenStpInterfaceImpl implements StpInterface {

    public List<String> getPermissionList(Object loginId, String loginType) {
        List<String> permList = LoginUtil.getPermList();
        return permList != null ? permList : new ArrayList<>();
    }

    public List<String> getRoleList(Object loginId, String loginType) {
        List<String> roleCodeList = LoginUtil.getRoleCodeList();
        return roleCodeList != null ? roleCodeList : new ArrayList<>();
    }
}
