package io.github.jpfast.common.security.util;

import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.extra.spring.SpringUtil;
import io.github.jpfast.common.core.base.BaseConstant;
import io.github.jpfast.common.security.domain.dto.LoginUser;
import io.github.jpfast.common.core.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.io.Serializable;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class LoginUtil {

    @SuppressWarnings("unchecked")
    private static <T> T redisHget(String key, String field) {
        try {
            Class<?> redisUtilClass = Class.forName("io.github.jpfast.redis.util.RedisUtil");
            Object redisUtil = SpringUtil.getBean(redisUtilClass);
            return (T) redisUtilClass.getMethod("hget", String.class, String.class).invoke(redisUtil, key, field);
        } catch (ClassNotFoundException e) {
            return null;
        } catch (Exception e) {
            log.debug("RedisUtil.hget failed", e);
            return null;
        }
    }

    private static void redisHset(String key, String field, Object value) {
        try {
            Class<?> redisUtilClass = Class.forName("io.github.jpfast.redis.util.RedisUtil");
            Object redisUtil = SpringUtil.getBean(redisUtilClass);
            redisUtilClass.getMethod("hset", String.class, String.class, Object.class).invoke(redisUtil, key, field, value);
        } catch (ClassNotFoundException ignored) {
        } catch (Exception e) {
            log.debug("RedisUtil.hset failed", e);
        }
    }

    public static String login(Object user) {
        try {
            user.getClass().getMethod("setPassword", String.class).invoke(user, (String) null);
            user.getClass().getMethod("setSalt", String.class).invoke(user, (String) null);
        } catch (Exception e) {
            log.warn("Failed to clear password/salt", e);
        }
        try {
            Object id = user.getClass().getMethod("getId").invoke(user);
            StpUtil.login(id);
            StpUtil.getSession().set("user", user);
        } catch (Exception e) {
            throw new BusinessException("登录失败: " + e.getMessage());
        }
        return StpUtil.getTokenValue();
    }

    public static void logout(String token) {
        StpUtil.logoutByTokenValue(token);
    }

    public static String getToken(HttpServletRequest request) {
        String tokenValue = StpUtil.getTokenValue();
        if (!StpUtil.isLogin()) {
            log.error("登录失效，请重新登录,uri=" + request.getRequestURI());
            throw new BusinessException(1003, "登录失效，请重新登录");
        }
        return tokenValue;
    }

    public static SaTokenInfo getLogin(String token) {
        SaTokenInfo tokenInfo = StpUtil.getTokenInfo();
        return tokenInfo;
    }

    public static String getLoginUserName() {
        LoginUser user = getLoginUser();
        return user != null ? user.getUserName() : null;
    }

    public static LoginUser getLoginUser() {
        Object userObj = getLoginSysUser();
        if (userObj == null) {
            return null;
        }
        LoginUser loginUser = new LoginUser();
        BeanUtils.copyProperties(userObj, loginUser);
        return loginUser;
    }

    public static Object getLoginSysUser() {
        try {
            return StpUtil.getSession().get("user");
        } catch (cn.dev33.satoken.exception.SaTokenContextException | cn.dev33.satoken.exception.NotLoginException e) {
            // 无 SaToken 上下文（如启动 Runner、无请求的非 Web 线程）或当前请求无有效登录态（如匿名访问）时视为未登录
            return null;
        }
    }

    public static LoginUser getLoginUser(String token) {
        Object loginId = StpUtil.getLoginIdByToken(token);
        if (loginId == null) {
            throw new BusinessException(1003, "登录失效，请重新登录");
        }
        Object userObj = StpUtil.getSessionByLoginId(loginId).get("user");
        if (userObj == null) {
            return null;
        }
        LoginUser loginUser = new LoginUser();
        BeanUtils.copyProperties(userObj, loginUser);
        return loginUser;
    }

    public static Long getLoginUserId() {
        Object userObj = StpUtil.getSession().get("user");
        if (userObj == null) {
            return null;
        }
        try {
            Object id = userObj.getClass().getMethod("getId").invoke(userObj);
            return (Long) id;
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    public static List<Long> getAllMenuIdList() {
        return getAllMenuIdList(null);
    }

    @SuppressWarnings("unchecked")
    public static List<Long> getAllMenuIdList(List<Long> roleList) {
        if (roleList == null) {
            roleList = getRoleIdList();
        }
        List<Long> menuIdList = new ArrayList<>();

        for (Long roleId : roleList) {
            List<Long> cached = redisHget(BaseConstant.CACHE_ALL_MENU_ID_LIST, roleId + "");
            if (cached != null) {
                menuIdList.addAll(cached);
            } else {
                try {
                    Class<?> serviceClass = Class.forName("io.github.jpfast.system.service.SysRoleMenuService");
                    Object service = SpringUtil.getBean(serviceClass);
                    List<Long> menuids = (List<Long>) serviceClass.getMethod("listAllMenuIdList", Long.class).invoke(service, roleId);
                    menuIdList.addAll(menuids);
                    redisHset(BaseConstant.CACHE_ALL_MENU_ID_LIST, roleId + "", menuids);
                } catch (ClassNotFoundException e) {
                    log.warn("SysRoleMenuService not available");
                } catch (Exception e) {
                    log.error("Failed to get menu id list", e);
                }
            }
        }

        return menuIdList;
    }

    @SuppressWarnings("unchecked")
    public static List<String> getPermList() {
        return getPermList(null);
    }

    @SuppressWarnings("unchecked")
    public static List<String> getPermList(List<Long> roleIdList) {
        if (roleIdList == null) {
            roleIdList = getRoleIdList();
        }
        List<String> permList = new ArrayList<>();

        if (CollUtil.isNotEmpty(roleIdList)) {
            if (roleIdList.contains(BaseConstant.ROLE_ID_SUPER_ADMIN_LONG)) {
                try {
                    Class<?> serviceClass = Class.forName("io.github.jpfast.system.service.SysMenuService");
                    Object service = SpringUtil.getBean(serviceClass);
                    List<?> menus = (List<?>) serviceClass.getMethod("selectMenuList", Map.class).invoke(service, new HashMap<>());
                    for (Object menu : menus) {
                        try {
                            String type = (String) menu.getClass().getMethod("getType").invoke(menu);
                            if ("F".equals(type)) {
                                String perms = (String) menu.getClass().getMethod("getPerms").invoke(menu);
                                permList.add(perms);
                            }
                        } catch (Exception ignored) {
                        }
                    }
                } catch (ClassNotFoundException e) {
                    log.warn("SysMenuService not available");
                } catch (Exception e) {
                    log.error("Failed to get perm list", e);
                }
            } else {
                for (Long roleId : roleIdList) {
                    List<String> cached = redisHget(BaseConstant.CACHE_ROLE_PERM_LIST, roleId + "");
                    if (cached != null) {
                        permList.addAll(cached);
                    } else {
                        try {
                            Class<?> serviceClass = Class.forName("io.github.jpfast.system.service.SysRoleMenuService");
                            Object service = SpringUtil.getBean(serviceClass);
                            List<String> perms = (List<String>) serviceClass.getMethod("listAllBtnPerm", Long.class).invoke(service, roleId);
                            permList.addAll(perms);
                            redisHset(BaseConstant.CACHE_ROLE_PERM_LIST, roleId + "", perms);
                        } catch (ClassNotFoundException e) {
                            log.warn("SysRoleMenuService not available");
                        } catch (Exception e) {
                            log.error("Failed to get perm list", e);
                        }
                    }
                }
            }
        }

        return permList;
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> getRoleList() {
        Object userObj = getLoginSysUser();
        if (userObj == null) {
            return new ArrayList<>();
        }
        try {
            Object roleList = userObj.getClass().getMethod("getRoleList").invoke(userObj);
            if (roleList == null) {
                return new ArrayList<>();
            }
            List<?> roles = (List<?>) roleList;
            return roles.stream().map(role -> {
                Map<String, Object> map = new HashMap<>();
                try {
                    map.put("id", role.getClass().getMethod("getId").invoke(role));
                    map.put("roleKey", role.getClass().getMethod("getRoleKey").invoke(role));
                } catch (Exception e) {
                    log.error("Failed to extract role info", e);
                }
                return map;
            }).collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Failed to get role list", e);
            return new ArrayList<>();
        }
    }

    public static List<Long> getRoleIdList() {
        return getRoleList().stream()
                .map(m -> (Long) m.get("id"))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    public static List<String> getRoleCodeList() {
        return getRoleList().stream()
                .map(m -> (String) m.get("roleKey"))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    public static void updateUser(Object user) {
        try {
            Object id = user.getClass().getMethod("getId").invoke(user);
            StpUtil.getSessionByLoginId(id).set("user", user);
        } catch (Exception e) {
            log.error("Failed to update user session", e);
        }
    }

    public static void updateLoginUser(LoginUser loginUser) {
        Object sysUser = getLoginSysUser();
        if (sysUser == null) {
            return;
        }
        try {
            if (loginUser.getUserName() != null) {
                sysUser.getClass().getMethod("setUserName", String.class).invoke(sysUser, loginUser.getUserName());
            }
            if (loginUser.getNickName() != null) {
                sysUser.getClass().getMethod("setNickName", String.class).invoke(sysUser, loginUser.getNickName());
            }
            if (loginUser.getAvatar() != null) {
                sysUser.getClass().getMethod("setAvatar", String.class).invoke(sysUser, loginUser.getAvatar());
            }
            if (loginUser.getEmail() != null) {
                sysUser.getClass().getMethod("setEmail", String.class).invoke(sysUser, loginUser.getEmail());
            }
            if (loginUser.getPhone() != null) {
                sysUser.getClass().getMethod("setPhone", String.class).invoke(sysUser, loginUser.getPhone());
            }
            if (loginUser.getDeptId() != null) {
                sysUser.getClass().getMethod("setDeptId", Long.class).invoke(sysUser, loginUser.getDeptId());
            }
            StpUtil.getSession().set("user", sysUser);
        } catch (Exception e) {
            log.error("Failed to update login user", e);
        }
    }

    public static void refreshLoginUser() {
        Object current = getLoginSysUser();
        if (current == null) {
            return;
        }
        try {
            Object id = current.getClass().getMethod("getId").invoke(current);
            Class<?> serviceClass = Class.forName("io.github.jpfast.system.service.SysUserService");
            Object service = SpringUtil.getBean(serviceClass);
            Object fresh = serviceClass.getMethod("getById", Serializable.class).invoke(service, id);
            if (fresh != null) {
                Object roleList = current.getClass().getMethod("getRoleList").invoke(current);
                fresh.getClass().getMethod("setRoleList", List.class).invoke(fresh, roleList);
                StpUtil.getSession().set("user", fresh);
            }
        } catch (ClassNotFoundException e) {
            log.warn("SysUserService not available");
        } catch (Exception e) {
            log.error("Failed to refresh login user", e);
        }
    }

    public static HttpServletRequest getRequest() {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        return request;
    }
}
