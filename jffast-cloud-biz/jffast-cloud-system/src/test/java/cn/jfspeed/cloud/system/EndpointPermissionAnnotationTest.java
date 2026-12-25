package cn.jfspeed.cloud.system;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cn.dev33.satoken.annotation.SaCheckPermission;

/**
 * 端点权限注解硬门禁（Cloud System 服务）：classpath 上 cn.jfspeed 包内每个带映射的
 * {@code @RestController} 方法，必须有 {@code @SaCheckPermission} 或在白名单登记理由。
 * <p>
 * 本服务的白名单以「架构豁免」为主，理由见下：
 * <ul>
 *   <li>{@code DemoController} / {@code DemoFeignController} —— 本服务按设计是不鉴权的业务服务
 *       （鉴权在网关），classpath 上没有 {@code jffast-system}，权限与角色列表恒为空，
 *       加了 {@code @SaCheckPermission} 会对所有人一律拒绝；</li>
 *   <li>{@code ConfigRefresh*} —— 运维配置刷新端点，同样无权限体系，靠网关白名单限制；</li>
 *   <li>Base 同步区条目 —— 与 {@code jffast-boot} 的测试一致；本服务 classpath 无 Base 系统模块时自动跳过。</li>
 * </ul>
 *
 * @author jffast
 */
class EndpointPermissionAnnotationTest {

    private static final int MIN_EXPECTED_ENDPOINTS = 80;

    /**
     * 豁免白名单：{@code 简单类名#方法名} 或 {@code 简单类名#*}（整类），值为豁免理由。
     */
    private static final Map<String, String> WHITELIST = new LinkedHashMap<>();

    static {
        // ---- Cloud 架构豁免（本服务无 jffast-system，权限体系不可用） ----
        WHITELIST.put("DemoController#*",
                "本服务 classpath 无 jffast-system，@SaCheckPermission 对所有人一律拒绝；"
                        + "细粒度限权走网关或 Feign 回调 system 校验");
        WHITELIST.put("DemoFeignController#*",
                "同 DemoController —— 权限与角色列表恒为空，鉴权职责在网关侧");
        WHITELIST.put("ConfigRefreshController#refresh",
                "运维配置刷新端点：类上 @ConditionalOnProperty 默认不装配，"
                        + "仅 jffast.cloud.config.refresh-enabled=true 时启用（网关无此路由，直连才可达）");
        // ---- Base 同步区（与 jffast-boot 的 EndpointPermissionAnnotationTest 逐条一致） ----
        WHITELIST.put("SysLoginController#*",
                "验证码/登录/手机号登录/登出：登录前匿名可达，走 Sa-Token 登录校验而非权限校验");
        WHITELIST.put("SysDashboardInnerController#*",
                "服务间内部端点：路径在 /internal/**（网关无此路由，浏览器不可达），"
                        + "已验签内部调用放行；非内部调用由控制器显式校验超管 / system:log:view");
        WHITELIST.put("OAuth2ClientFlowController#*",
                "authorize/callback 回调无法携带登录态，已在 jffast.security.auth-excludes 放行");
        WHITELIST.put("SocialLoginController#*",
                "authorize/callback 为登录前匿名跳转；bind/unbind/listBinds 是个人维度绑定管理，仅需登录态");
        WHITELIST.put("SysUserController#getLoginUserInfo", "本人信息，登录态即可");
        WHITELIST.put("SysUserController#updatePassword", "本人改密（内部强制 loginId + @RateLimit），登录态即可");
        WHITELIST.put("SysUserController#updateProfile", "本人资料，登录态即可");
        WHITELIST.put("SysUserController#upload", "通用附件上传（个人资料场景），登录态 + @RateLimit 兜底");
        WHITELIST.put("SysUserController#uploadHead", "本人头像上传，登录态 + @RateLimit 兜底");
        // ---- 文件签名直显：匿名端点，凭票据而非凭登录态 ----
        WHITELIST.put("SysFileViewController#view",
                "签名直显端点：<img>/<t-avatar> 无法携带 Authorization 头，故凭短期 HMAC 票据匿名访问；"
                        + "凭据是票据本身（验签 + 未过期 + path id 一致 + 票据租户 == 记录 tenant_id），"
                        + "已在 SaTokenConfig 的 /sys/file/view/** 白名单与网关 /api/sys/file/view/** 放行");
        WHITELIST.put("SysFileController#signedUrl",
                "换发文件签名 URL：归属校验在服务层（文件必须属于当前用户，超管不限归属），"
                        + "不设功能权限码——普通用户读自己的文件不该被 system:file:view 卡住，"
                        + "而 system:file:download 之类的功能码管的是管理页的批量操作");
        WHITELIST.put("SysMenuController#routes", "返回当前用户自己的菜单树（前端装配路由），登录态即可");
        WHITELIST.put("SysNotificationController#markAllAsRead", "本人通知，userId 取自登录态");
        WHITELIST.put("SysNotificationController#markAsRead", "本人通知，userId 取自登录态且服务层校验归属");
        WHITELIST.put("SysNotificationController#unreadCount", "本人通知未读角标，登录态即可");
        WHITELIST.put("SysNotificationController#userNotificationPage", "本人通知分页，登录态即可");
        WHITELIST.put("SysNotificationController#userNotifications", "本人通知列表，登录态即可");
        WHITELIST.put("SysFileController#signedUrl",
                "登录态 + signOwned 校验归属与租户后签发；沿用既有契约，不新增权限码");
        WHITELIST.put("SysFileViewController#view",
                "匿名直显：HMAC 票据 + 有效期 + 文件 ID + 租户 + 记录校验，不能加登录权限码");
        // ---- 字典项查询：前端下拉框/单选组的基础取值接口（base 同步带入） ----
        WHITELIST.put("SysDictController#getByTypeCode",
                "登录即可：字典项是全局只读基础数据，任何登录用户的下拉框都要用；"
                        + "字典管理页（/page、增删改）仍走 system:dict:* 权限码");
    }

    private static final Class<? extends Annotation>[] MAPPING_ANNOTATIONS = new Class[]{
            RequestMapping.class, GetMapping.class, PostMapping.class, PutMapping.class,
            DeleteMapping.class, PatchMapping.class};

    @Test
    @DisplayName("所有带映射的 RestController 方法：有 @SaCheckPermission 或在白名单登记理由")
    void everyMappedEndpointHasPermissionOrWhitelistEntry() throws Exception {
        Map<String, Boolean> bare = new TreeMap<>();
        Set<String> scannedClasses = new LinkedHashSet<>();
        int endpointCount = 0;

        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        for (BeanDefinition bd : scanner.findCandidateComponents("cn.jfspeed")) {
            String className = bd.getBeanClassName();
            if (className == null) {
                continue;
            }
            Class<?> clazz = Class.forName(className, false,
                    Thread.currentThread().getContextClassLoader());
            if (clazz.isInterface() || Modifier.isAbstract(clazz.getModifiers())) {
                continue;
            }
            scannedClasses.add(clazz.getSimpleName());
            for (Method method : clazz.getDeclaredMethods()) {
                if (!hasMapping(method)) {
                    continue;
                }
                endpointCount++;
                if (hasPermission(method, clazz)) {
                    continue;
                }
                bare.put(clazz.getSimpleName() + "#" + method.getName(), false);
            }
        }

        assertTrue(endpointCount >= MIN_EXPECTED_ENDPOINTS,
                "扫描到的端点过少（" + endpointCount + "）——classpath 或扫描范围可能异常");

        StringBuilder missing = new StringBuilder();
        for (Map.Entry<String, Boolean> entry : new TreeMap<>(bare).entrySet()) {
            String key = entry.getKey();
            String owner = key.substring(0, key.lastIndexOf('#'));
            if (WHITELIST.containsKey(key) || WHITELIST.containsKey(owner + "#*")) {
                bare.put(key, true);
            } else {
                missing.append("\n  - ").append(key);
            }
        }
        if (missing.length() > 0) {
            fail("裸端点未登记：" + missing
                    + "\n  处置：首选补 @SaCheckPermission；确实只需登录态/必须匿名/架构豁免的，"
                    + "在 WHITELIST 中登记 key 与理由，并在端点处注释原因。");
        }

        for (Map.Entry<String, String> entry : WHITELIST.entrySet()) {
            String key = entry.getKey();
            String owner = key.substring(0, key.lastIndexOf('#'));
            String method = key.substring(key.lastIndexOf('#') + 1);
            if (!scannedClasses.contains(owner)) {
                continue;
            }
            if (method.equals("*")) {
                assertTrue(bare.keySet().stream().anyMatch(k -> k.startsWith(owner + "#")),
                        "白名单条目过期（" + owner + " 已无裸端点）：" + key + " —— " + entry.getValue());
            } else {
                assertTrue(Boolean.TRUE.equals(bare.get(key)),
                        "白名单条目过期（" + key + " 已加权限码或已删除）：" + entry.getValue());
            }
        }
    }

    private static boolean hasMapping(Method method) {
        for (Class<? extends Annotation> type : MAPPING_ANNOTATIONS) {
            if (method.isAnnotationPresent(type)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasPermission(Method method, Class<?> clazz) {
        if (method.isAnnotationPresent(SaCheckPermission.class)) {
            return true;
        }
        for (Class<?> c = clazz; c != null && c != Object.class; c = c.getSuperclass()) {
            if (c.isAnnotationPresent(SaCheckPermission.class)) {
                return true;
            }
        }
        return false;
    }
}
