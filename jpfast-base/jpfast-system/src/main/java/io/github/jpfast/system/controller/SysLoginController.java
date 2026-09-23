package io.github.jpfast.system.controller;

import cn.hutool.captcha.CaptchaUtil;
import cn.hutool.captcha.LineCaptcha;
import cn.hutool.captcha.generator.RandomGenerator;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.StrUtil;
import io.github.jpfast.common.web.domain.dto.R;
import io.github.jpfast.common.core.util.generator.IdUtils;
import io.github.jpfast.system.domain.dto.SysLoginRequest;
import io.github.jpfast.common.core.base.BaseConstant;
import io.github.jpfast.common.security.spi.LoginPolicyProvider;
import io.github.jpfast.common.security.util.LoginUtil;
import io.github.jpfast.common.security.util.RSAUtil;
import io.github.jpfast.common.security.util.EncryptionUtil;
import io.github.jpfast.common.web.util.IPUtil;
import io.github.jpfast.common.core.exception.BusinessException;
import io.github.jpfast.common.core.util.TreeUtil;
import io.github.jpfast.redis.util.RedisUtil;
import io.github.jpfast.system.domain.dto.RouterVo;
import io.github.jpfast.system.entity.SysLog;
import io.github.jpfast.system.entity.SysMenu;
import io.github.jpfast.system.entity.SysSafe;
import io.github.jpfast.system.entity.SysUser;
import io.github.jpfast.system.service.SysLogService;
import io.github.jpfast.system.service.SysMenuService;
import io.github.jpfast.system.service.SysSafeService;
import io.github.jpfast.system.service.SysUserService;
import io.github.jpfast.log.annotation.SLog;
import com.github.xiaoymin.knife4j.annotations.ApiOperationSupport;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import javax.imageio.ImageIO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.awt.image.BufferedImage;
import java.io.OutputStream;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;


@Slf4j
@RestController
@RequestMapping("/sys")
@Tag(name = "登录管理")
public class SysLoginController {

    @Resource
    private SysSafeService sysSafeService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysLogService sysLogService;
    @Resource
    private SysMenuService sysMenuService;

    /**
     * 登录安全策略扩展点（可选）：Pro 版安全策略 Starter 提供实现后生效，
     * Base 单独运行时为空实现，行为与改造前一致。
     */
    private final ObjectProvider<LoginPolicyProvider> loginPolicyProvider;

    public SysLoginController(ObjectProvider<LoginPolicyProvider> loginPolicyProvider) {
        this.loginPolicyProvider = loginPolicyProvider;
    }

    private static final int DEFAULT_ERROR_COUNT = 3;

    private Map<String,Object> userLogin(SysUser user,SysLog sysLog,SysSafe safe,String info){
        sysUserService.setDataScope(user);
        String token = LoginUtil.login(user);

        user.setPassword(null);
        user.setSalt(null);
        Map<String, Object> map = new HashMap<>();
        map.put("token",token);
        map.put("user",user);

        // 密码过期检查：pwdCycle > 0 时启用，单位天
        if (safe.getPwdCycle() != null && safe.getPwdCycle() > 0 && user.getUpdatePwdTime() != null) {
            long daysBetween = java.time.Duration.between(
                    user.getUpdatePwdTime(), java.time.LocalDateTime.now()).toDays();
            if (daysBetween >= safe.getPwdCycle()) {
                map.put("passwordExpired", true);
                map.put("passwordExpiredMsg", "密码已过期，请修改密码");
            }
        }

        if (user.getTenantId() != null) {
            map.put("tenantId", user.getTenantId());
        }

        sysLog.setInfo(info+"登录成功");
        sysLogService.save(sysLog);
        return map;
    }

    @GetMapping("/getUserInfo")
    @Operation(summary = "获取当前登录用户信息（菜单+权限）")
    public R getUserInfo() {
        SysUser user = (SysUser) LoginUtil.getLoginSysUser();
        if (user == null) {
            return R.error("用户未登录");
        }

        Map<String, Object> map = new HashMap<>();
        map.put("user", user);

        List<Long> roleIdList = LoginUtil.getRoleIdList();
        map.put("permissions", LoginUtil.getPermList(roleIdList));

        Map<String,Object> menuMap = new HashMap<>();
        boolean isSuperAdmin = roleIdList != null && roleIdList.stream()
                .anyMatch(id -> id.equals(BaseConstant.ROLE_ID_SUPER_ADMIN_LONG));
        if (!isSuperAdmin && roleIdList != null && !roleIdList.isEmpty()) {
            menuMap.put("id", roleIdList.get(0));
        }
        List<SysMenu> menuList = sysMenuService.selectMenuList(menuMap);
        menuList = menuList.stream()
                .filter(m -> !"F".equals(m.getType()))
                .collect(Collectors.toList());
        List<SysMenu> tree = TreeUtil.buildTreeIsRoot(menuList, BaseConstant.PARENT_ID);
        List<RouterVo> routers = sysMenuService.buildMenus(tree);
        map.put("menuRoutes", routers);

        if (user.getTenantId() != null) {
            map.put("tenantId", user.getTenantId());
        }

        return R.success(map);
    }

    @PostMapping("/login")
    @ApiOperationSupport(order = 1)
    @Operation(summary = "用户名密码登录")
    @Parameter(name = "loginDTO", description = "登录用户对象")
    public R login(@RequestBody @Validated SysLoginRequest loginDTO, HttpServletRequest request){
        String userName = loginDTO.getUserName();
        String password = loginDTO.getPassword();
        try {
            // 登录安全策略前置校验（IP 白名单 / 登录频率限制）；未装配策略时为空实现
            LoginPolicyProvider policy = loginPolicyProvider.getIfAvailable();
            if (policy != null) {
                policy.checkLoginAllowed(userName, request);
            }

            // 检查是否需要验证码（登录失败 >= 2 次时需要）
            if (RedisUtil.hasKey(BaseConstant.CACHE_ERROR_COUNT+userName)){
                int errorNum = Integer.parseInt(RedisUtil.hget(BaseConstant.CACHE_ERROR_COUNT+userName,"errorNum").toString());
                if (errorNum >= 2) {
                    String code = loginDTO.getCode();
                    String key = loginDTO.getKey();
                    if (StrUtil.isBlank(code) || StrUtil.isBlank(key)) {
                        return R.error("请输入图形验证码");
                    }
                    String cachedCode = RedisUtil.get(BaseConstant.CACHE_VER_CODE+key);
                    if (cachedCode == null) {
                        return R.error("验证码已失效，请重新获取");
                    }
                    if (!code.equalsIgnoreCase(cachedCode)) {
                        return R.error("验证码错误");
                    }
                    // 验证码使用后立即删除，防止重放
                    RedisUtil.del(BaseConstant.CACHE_VER_CODE+key);
                }
            }

            password = RSAUtil.decryptPwd(password);
            SysSafe safe = sysSafeService.list().get(0);
            SysUser user = passwordErrorNum(userName, password, safe, request);
            SysLog sysLog = new SysLog(IPUtil.getIpAddress(request),"用户登录",request.getRequestURI());
            sysLog.setId(IdUtils.snowflakeShort());
            sysLog.setCreateBy(user.getId());
            sysLog.setState("成功");
            Map<String,Object> map = userLogin(user,sysLog,safe,userName);
            return R.success(map);
        } catch (BusinessException e) {
            SysUser user = sysUserService.getUser(null,userName,null);
            SysLog sysLog = new SysLog(IPUtil.getIpAddress(request),"用户登录",request.getRequestURI());
            sysLog.setId(IdUtils.snowflakeShort());
            sysLog.setCreateBy(user != null ? user.getId() : null);
            sysLog.setInfo("用户名："+userName+"，异常信息："+e.getMessage());
            sysLog.setState("失败");
            sysLogService.save(sysLog);
            return R.error(e.getCode(),e.getMessage());
        }catch (Exception e) {
            SysUser user = sysUserService.getUser(null,userName,null);
            SysLog sysLog = new SysLog(IPUtil.getIpAddress(request),"用户登录",request.getRequestURI());
            sysLog.setId(IdUtils.snowflakeShort());
            sysLog.setCreateBy(user != null ? user.getId() : null);
            sysLog.setInfo("用户名："+userName+"，异常信息："+e.getMessage());
            sysLog.setState("失败");
            sysLogService.save(sysLog);
            log.error("",e);
            return R.error(BaseConstant.UNKNOWN_EXCEPTION);
        }
    }

    @GetMapping(value = "/getCode")
    @Operation(summary = "获取图形验证码")
    public void getCode(@RequestParam String key, HttpServletResponse response) {
        try {
            response.setHeader("Pragma", "No-cache");
            response.setHeader("Cache-Control", "no-cache");
            response.setDateHeader("Expires", 0);
            response.setContentType("image/jpeg");

            RandomGenerator randomGenerator = new RandomGenerator(BaseConstant.CACHE_CAPTCHA_CHARS, 4);
            LineCaptcha lineCaptcha = CaptchaUtil.createLineCaptcha(100, 42,4,50);
            lineCaptcha.setGenerator(randomGenerator);
            BufferedImage image = lineCaptcha.getImage();
            OutputStream out = response.getOutputStream();
            // 以前端传入的 key 存储，有效期 60 秒
            RedisUtil.set(BaseConstant.CACHE_VER_CODE+key, lineCaptcha.getCode(), 60);
            ImageIO.write(image, "png", out);
        } catch (Exception e) {
            log.error("",e);
        }
    }

    @GetMapping("/needCaptcha")
    @Operation(summary = "检查是否需要验证码（登录失败超过阈值时需要）")
    public R needCaptcha(@RequestParam String userName) {
        boolean need = false;
        if (RedisUtil.hasKey(BaseConstant.CACHE_ERROR_COUNT+userName)){
            int errorNum = Integer.parseInt(RedisUtil.hget(BaseConstant.CACHE_ERROR_COUNT+userName,"errorNum").toString());
            // 失败 2 次及以上需要验证码
            need = errorNum >= 2;
        }
        return R.success(need);
    }

    @PostMapping("/phoneLogin")
    @Operation(summary = "手机号码和短信验证码登录")
    public R phoneLogin(@RequestParam String phone, @RequestParam String code, HttpServletRequest request) {
        try {
            if (StrUtil.isBlank(phone) || StrUtil.isBlank(code)) {
                return R.error("手机号和验证码不能为空");
            }

            // 登录安全策略前置校验（IP 白名单 / 登录频率限制）
            LoginPolicyProvider policy = loginPolicyProvider.getIfAvailable();
            if (policy != null) {
                policy.checkLoginAllowed(phone, request);
            }

            SysUser user = sysUserService.getUser(null, null, phone);
            if (user == null) {
                return R.error("用户不存在");
            }

            String verCode = RedisUtil.get(BaseConstant.CACHE_VER_CODE + phone);
            if (Objects.isNull(verCode) || !code.equals(verCode)) {
                return R.error("验证码错误或已失效，请重新发送");
            }
            RedisUtil.del(BaseConstant.CACHE_VER_CODE + phone);

            SysLog sysLog = new SysLog(IPUtil.getIpAddress(request), "手机号码登录", "phoneLogin");
            sysLog.setId(IdUtils.snowflakeShort());
            sysLog.setCreateBy(user.getId());
            sysLog.setState("成功");
            SysSafe safe = sysSafeService.list().get(0);
            Map<String, Object> map = userLogin(user, sysLog, safe, phone);
            return R.success(map);
        } catch (BusinessException e) {
            SysUser user = sysUserService.getUser(null, null, phone);
            SysLog sysLog = new SysLog(IPUtil.getIpAddress(request), "手机号码登录", "phoneLogin");
            sysLog.setId(IdUtils.snowflakeShort());
            sysLog.setCreateBy(user != null ? user.getId() : null);
            sysLog.setInfo(e.getMessage());
            sysLog.setState("失败");
            sysLogService.save(sysLog);
            return R.error(e.getCode(), e.getMessage());
        } catch (Exception e) {
            SysUser user = sysUserService.getUser(null, null, phone);
            SysLog sysLog = new SysLog(IPUtil.getIpAddress(request), "手机号码登录", "phoneLogin");
            sysLog.setId(IdUtils.snowflakeShort());
            sysLog.setCreateBy(user != null ? user.getId() : null);
            sysLog.setInfo(BaseConstant.UNKNOWN_EXCEPTION);
            sysLog.setState("失败");
            sysLogService.save(sysLog);
            log.error("", e);
            return R.error(BaseConstant.UNKNOWN_EXCEPTION);
        }
    }

    @GetMapping(value = "/sendPhoneCode")
    @Operation(summary = "发送手机短信验证码")
    public R sendPhoneCode(String phone) {
        return R.error("短信功能仅在 Pro 版本中可用");
    }

    @SLog(title = "退出登录")
    @DeleteMapping("/logout")
    @Operation(summary = "退出登录")
    public R logout(HttpServletRequest request){
        String token = request.getHeader(BaseConstant.TOKEN_HEADER);
        LoginUtil.logout(token);
        return R.success("退出登录成功");
    }

    private boolean lockedUser(long currentTime, String userName, int maxErrorCount){
        boolean flag = false;
        if (RedisUtil.hasKey(BaseConstant.CACHE_ERROR_COUNT+userName)){
            long loginTime = Long.parseLong(RedisUtil.hget(BaseConstant.CACHE_ERROR_COUNT+userName, "loginTime").toString());
            int i = Integer.parseInt(RedisUtil.hget(BaseConstant.CACHE_ERROR_COUNT+userName,"errorNum").toString());
            if (i >= maxErrorCount && currentTime < loginTime){
                Duration between = LocalDateTimeUtil.between(LocalDateTimeUtil.of(currentTime), LocalDateTimeUtil.of(loginTime));
                throw new BusinessException(1004,"账号锁定中，还没到允许登录的时间，请"+between.toMinutes()+"分钟后再尝试");
            }else{
                flag = true;
            }
        }
        return flag;
    }

    private SysUser passwordErrorNum(String userName,String password,SysSafe sysSafe,HttpServletRequest request) throws InvalidKeySpecException, NoSuchAlgorithmException {
        SysUser user = sysUserService.getUser(null,userName,null);
        boolean authenticate = EncryptionUtil.verifyPassword(password, user.getPassword());
        LoginPolicyProvider policy = loginPolicyProvider.getIfAvailable();
        if (authenticate) {
            RedisUtil.del(BaseConstant.CACHE_ERROR_COUNT+userName);
            // 策略回调：清零失败计数、记录成功登录等
            if (policy != null) {
                policy.onLoginSuccess(user.getId(), userName, request);
            }
        } else {
            // 策略回调：按可配置阈值累加失败次数并触发锁定
            if (policy != null) {
                policy.onLoginFailure(userName, request);
            }
            long currentTime = System.currentTimeMillis();

            int maxErrorCount = DEFAULT_ERROR_COUNT;
            String str = "15";
            long timeStamp = System.currentTimeMillis()+900000;
            if (sysSafe.getPwdLoginLimit()==1){
                maxErrorCount = 5;
                str = "30";
                timeStamp = System.currentTimeMillis()+1800000;
            }

            boolean flag = lockedUser(currentTime, userName, maxErrorCount);

            if (RedisUtil.hasKey(BaseConstant.CACHE_ERROR_COUNT+userName)){
                int i = Integer.parseInt(RedisUtil.hget(BaseConstant.CACHE_ERROR_COUNT+userName,"errorNum").toString());
                if (flag && i==maxErrorCount){
                    RedisUtil.hset(BaseConstant.CACHE_ERROR_COUNT+userName,"errorNum",1);
                }else {
                    RedisUtil.hincr(BaseConstant.CACHE_ERROR_COUNT+userName,"errorNum",1);
                }
                RedisUtil.hset(BaseConstant.CACHE_ERROR_COUNT+userName,"loginTime",timeStamp);
            }else {
                Map<String,Object> map = new HashMap<>();
                map.put("errorNum",1);
                map.put("loginTime",timeStamp);
                RedisUtil.hmset(BaseConstant.CACHE_ERROR_COUNT+userName, map, -1);
            }
            int i = Integer.parseInt(RedisUtil.hget(BaseConstant.CACHE_ERROR_COUNT+userName,"errorNum").toString());
            if (i==maxErrorCount){
                throw new BusinessException(1004,"您的密码已错误"+maxErrorCount+"次，现已被锁定，"+str+"分钟后再尝试");
            }
            throw new BusinessException(1000,"密码错误，总登录次数"+maxErrorCount+"次，剩余次数: " + (maxErrorCount-i));
        }
        return user;
    }
}
