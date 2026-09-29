package io.github.jpfast.system.controller;


import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import io.github.jpfast.common.security.spi.LoginPolicyProvider;
import io.github.jpfast.common.security.util.RSAUtil;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.github.jpfast.system.entity.SysLog;
import io.github.jpfast.system.service.SysLogService;
import io.github.jpfast.system.domain.dto.SysPasswordRequest;
import io.github.jpfast.system.domain.dto.SysUserProfileRequest;
import io.github.jpfast.system.domain.dto.SysUserSaveRequest;
import io.github.jpfast.system.entity.SysDept;
import io.github.jpfast.system.entity.SysRole;
import io.github.jpfast.common.core.base.BaseConstant;
import io.github.jpfast.common.core.config.JpFastSystemProperties;
import io.github.jpfast.redis.util.RedisUtil;
import io.github.jpfast.common.data.base.BaseController;
import io.github.jpfast.common.security.util.LoginUtil;
import io.github.jpfast.common.core.util.page.PageReq;
import io.github.jpfast.system.entity.SysUser;
import io.github.jpfast.file.service.FileStorageService;
import io.github.jpfast.system.service.SysSafeService;
import io.github.jpfast.system.service.SysUserService;
import io.github.jpfast.log.annotation.SLog;
import io.github.jpfast.security.annotation.DistributedLock;
import io.github.jpfast.security.annotation.Idempotent;
import io.github.jpfast.security.annotation.RateLimit;
import io.github.jpfast.common.security.util.EncryptionUtil;
import io.github.jpfast.common.web.domain.dto.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/sys/user")
@Tag(name = "用户管理")
public class SysUserController extends BaseController<SysUserService,SysUser> {

    @Resource
    private SysSafeService sysSafeService;
    @Resource
    private FileStorageService fileStorageService;
    @Resource
    private SysLogService sysLogService;
    /** 初始密码（jpfast.system.init-password）：重置密码写入值 + 新密码禁用值的比对基准 */
    @Resource
    private JpFastSystemProperties jpFastSystemProperties;

    /**
     * 密码策略扩展点（可选）：可插拔安全策略 Starter 提供实现后生效，
     * Base 单独运行时为空实现，改密流程行为与改造前一致。
     */
    private final ObjectProvider<LoginPolicyProvider> loginPolicyProvider;

    public SysUserController(ObjectProvider<LoginPolicyProvider> loginPolicyProvider) {
        this.loginPolicyProvider = loginPolicyProvider;
    }

    // 登录态即可：本人信息（userId 取自登录态），任何登录用户都可见，故不设权限码
    @GetMapping("/getLoginUser")
    @Operation(summary = "获取当前登录用户信息")
    public R getLoginUserInfo() {
        Map<String,Object> map = new HashMap<>();
        SysUser user = (SysUser) LoginUtil.getLoginSysUser();
        if ("1".equals(user.getIsBusinessUser())) {
            map.put("user",user);
            map.put("permissions", LoginUtil.getPermList(Convert.toList(Long.class,user.getRoleId())));
        } else {
            if (user.getUpdatePwdTime() == null){
                SysUser byId = service.getById(user.getId());
                user.setUpdatePwdTime(byId.getUpdatePwdTime());
            }
            sysSafeService.getPwdCycle(map,user.getUpdatePwdTime());
            map.put("user",user);
            List<Long> roleIdList = user.getRoleList() == null ? new ArrayList<>() : user.getRoleList().stream().map(t->t.getId()).collect(Collectors.toList());
            map.put("permissions", LoginUtil.getPermList(roleIdList));
        }
        return R.success(map);
    }

    @GetMapping("/page")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:user:view")
    @Operation(summary = "用户列表")
    public R list(@RequestParam Map<String,Object> map, @ParameterObject PageReq pageReq) {
        pageReq.setQueryBean(map);
        return R.success(service.page(pageReq));
    }

    @GetMapping("/all")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:user:view")
    @Operation(summary = "获取全部用户")
    public R<List<SysUser>> all() {
        List<SysUser> users = service.list();
        users.forEach(user -> {
            user.setPassword(null);
            user.setSalt(null);
        });
        return R.success(users);
    }

    @GetMapping("/detail/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:user:view")
    @Operation(summary = "根据id获取用户")
    public R<SysUser> getById(@PathVariable("id")Long id) {
        SysUser user = service.getUser(id, null, null);
        if (user != null) {
            user.setPassword(null);
            user.setSalt(null);
        }
        return R.success(user);
    }

    @SLog(title = "新增用户")
    @PostMapping("/create")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:user:add")
    @RateLimit(value = "default")
    @Idempotent(expire = 5, message = "请勿重复提交新增用户请求")
    @Operation(summary = "新增用户")
    public R insert(@RequestBody @Validated SysUserSaveRequest req) throws NoSuchAlgorithmException, InvalidKeySpecException {
        SysUser user = toUser(req);
        if (service.checkUserNameAndPhone(user.getUserName(), user.getPhone(), user.getId())) {
            return R.error("用户名或手机号码已存在");
        }
        String password = RSAUtil.decryptPwd(req.getPassword());
        password = EncryptionUtil.getEncryptPassword(password);
        user.setPassword(password);
        service.saveUser(user);
        return R.success();
    }

    @SLog(title = "修改用户")
    @PutMapping("/update")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:user:update")
    @DistributedLock(key = "'user:' + #req.id", expireTime = 10000)
    @Operation(summary = "修改用户")
    public R update(@RequestBody @Validated SysUserSaveRequest req) {
        SysUser user = toUser(req);
        if (service.checkUserNameAndPhone(user.getUserName(), user.getPhone(), user.getId())) {
            return R.error("用户名或手机号码已存在");
        }
        service.saveUser(user);
        if (user.getId().equals(loginId())) {
            SysUser userById = service.getUser(user.getId(), null, null);
            service.setDataScope(userById);
            LoginUtil.updateUser(userById);
        }
        return R.success();
    }

    @SLog(title = "删除用户")
    @DeleteMapping("/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:user:delete")
    @Operation(summary = "删除用户")
    public R delete(@PathVariable("id") Long id) {
        SysUser user = service.getById(id);
        if (user != null && BaseConstant.SUPER_ADMIN.equals(user.getUserName())) {
            return R.error("admin用户禁止删除");
        }
        service.removeById(id);
        return R.success();
    }

    // 登录态即可：本人改密（方法内强制 loginId + @RateLimit），普通用户必须能自助改密，故不设权限码
    @SLog(title = "修改密码")
    @PostMapping("/updatePassword")
    @RateLimit(value = "default")
    @Operation(summary = "修改密码")
    public R updatePassword(@RequestBody @Validated SysPasswordRequest passwordDto) throws InvalidKeySpecException, NoSuchAlgorithmException {
        // 仅允许修改当前登录用户本人的密码（目标始终为 loginId，请求体 userId 可选且必须一致）
        Long currentId = loginId();
        if (passwordDto.getUserId() != null && !passwordDto.getUserId().equals(currentId)) {
            return R.error("只能修改本人密码");
        }
        String oldPassword = RSAUtil.decryptPwd(passwordDto.getOldPassword());
        String newPassword = RSAUtil.decryptPwd(passwordDto.getNewPassword());
        if (StrUtil.isEmpty(oldPassword) || StrUtil.isEmpty(newPassword)){
            return R.error("数据解密失败");
        }
        if (jpFastSystemProperties.getInitPassword().equals(newPassword)){
            return R.error("新密码不可与初始密码相同");
        }
        if (!validatePasswordStrength(newPassword)) {
            return R.error("密码强度不足：需8-20位，包含大小写字母、数字和特殊字符");
        }
        // 密码策略扩展点（可插拔 Starter 提供实现后生效）：可配置复杂度、历史密码不可复用、弱口令拦截
        LoginPolicyProvider loginPolicyProvider = this.loginPolicyProvider.getIfAvailable();
        if (loginPolicyProvider != null) {
            loginPolicyProvider.validateNewPassword(currentId, newPassword);
        }
        SysUser user = service.getById(currentId);
        if (user == null) {
            return R.error("用户不存在");
        }
        boolean authenticate = EncryptionUtil.verifyPassword(oldPassword, user.getPassword());
        if (!authenticate){
            return R.error("旧密码错误");
        }
        String password = EncryptionUtil.getEncryptPassword(newPassword);
        UpdateWrapper<SysUser> updateWrapper = new UpdateWrapper<>();
        updateWrapper.set("password", password);
        updateWrapper.set("update_pwd_time", LocalDateTime.now());
        updateWrapper.eq("id",user.getId());
        service.update(updateWrapper);
        return R.success();
    }

    @SLog(title = "重置密码")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:user:resetPassword")
    @PostMapping("/resetPassword")
    @Operation(summary = "重置密码")
    public R resetPassword(@RequestBody @Validated SysPasswordRequest passwordDto) throws InvalidKeySpecException, NoSuchAlgorithmException {
        if (passwordDto.getUserId() == null) {
            return R.error("用户ID不能为空");
        }
        SysUser user = service.getById(passwordDto.getUserId());
        if (user == null){
            return R.error("用户不存在");
        }
        String password = EncryptionUtil.getEncryptPassword(jpFastSystemProperties.getInitPassword());
        UpdateWrapper<SysUser> updateWrapper = new UpdateWrapper<>();
        updateWrapper.set("password", password);
        updateWrapper.set("update_pwd_time", LocalDateTime.now());
        updateWrapper.eq("id",user.getId());
        service.update(updateWrapper);
        return R.success();
    }

    @SLog(title = "解锁账号")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:user:unlock")
    @PostMapping("/unlock")
    @Operation(summary = "解锁账号（清除登录失败计数）")
    public R unlock(@RequestParam Long userId) {
        SysUser user = service.getById(userId);
        if (user == null) {
            return R.error("用户不存在");
        }
        RedisUtil.del(BaseConstant.CACHE_ERROR_COUNT + user.getUserName());
        return R.success("账号解锁成功");
    }

    /**
     * 密码强度校验：8-20位，包含大小写字母、数字和特殊字符
     */
    private boolean validatePasswordStrength(String password) {
        if (password == null || password.length() < 8 || password.length() > 20) {
            return false;
        }
        boolean hasUpper = false, hasLower = false, hasDigit = false, hasSpecial = false;
        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isLowerCase(c)) hasLower = true;
            else if (Character.isDigit(c)) hasDigit = true;
            else hasSpecial = true;
        }
        return hasUpper && hasLower && hasDigit && hasSpecial;
    }

    /** DTO → 实体：只映射白名单字段，不暴露 salt/createBy/dataScope 等 */
    private SysUser toUser(SysUserSaveRequest req) {
        SysUser user = new SysUser();
        user.setId(req.getId());
        user.setUserName(req.getUserName());
        user.setRealName(req.getRealName());
        user.setNickName(req.getNickName());
        user.setPhone(req.getPhone());
        user.setEmail(req.getEmail());
        user.setAvatar(req.getAvatar());
        user.setState(req.getState());
        user.setDeptId(req.getDeptId());
        if (req.getRoleList() != null) {
            user.setRoleList(req.getRoleList().stream()
                    .filter(r -> r != null && r.getId() != null)
                    .map(r -> {
                        SysRole role = new SysRole();
                        role.setId(r.getId());
                        return role;
                    })
                    .collect(Collectors.toList()));
        }
        if (req.getDeptList() != null) {
            user.setDeptList(req.getDeptList().stream()
                    .filter(d -> d != null && d.getId() != null)
                    .map(d -> {
                        SysDept dept = new SysDept();
                        dept.setId(d.getId());
                        return dept;
                    })
                    .collect(Collectors.toList()));
        }
        return user;
    }

    // 登录态即可：通用附件上传（个人资料场景），登录态 + @RateLimit 兜底，故不设权限码
    @SLog(title = "上传文件")
    @PostMapping("/upload")
    @RateLimit(value = "default")
    @Operation(summary = "上传文件")
    public R upload(@RequestParam MultipartFile file) throws IOException {
        String fileName = file.getOriginalFilename();
        String imgUrl = fileStorageService.uploadFile("bi-single", fileName, file);
        return R.success(imgUrl);
    }

    // 登录态即可：本人头像上传，登录态 + @RateLimit 兜底，故不设权限码
    @SLog(title = "上传头像")
    @PostMapping("/uploadHead")
    @RateLimit(value = "default")
    @Operation(summary = "上传头像")
    public R uploadHead(@RequestParam MultipartFile file) throws IOException {
        String fileName = file.getOriginalFilename();
        String imgUrl = fileStorageService.uploadImgFile("insurance-validation", fileName, file);
        UpdateWrapper<SysUser> updateWrapper = new UpdateWrapper<>();
        updateWrapper.set("avatar",imgUrl);
        updateWrapper.eq("id", loginId());
        service.update(updateWrapper);
        return R.success(imgUrl);
    }

    // 登录态即可：本人资料（方法内仅取登录态用户），故不设权限码
    /**
     * 修改个人资料（仅当前登录用户本人）
     */
    @SLog(title = "修改个人资料")
    @PostMapping("/updateProfile")
    @Operation(summary = "修改个人资料")
    public R updateProfile(@RequestBody @Validated SysUserProfileRequest req) {
        Long currentId = loginId();
        if (req.getId() == null || !req.getId().equals(currentId)) {
            return R.error("只能修改本人资料");
        }
        if (StrUtil.isNotBlank(req.getPhone()) && service.checkUserNameAndPhone(null, req.getPhone(), currentId)) {
            return R.error("手机号码已被占用");
        }
        SysUser update = new SysUser();
        update.setId(currentId);
        update.setRealName(req.getRealName());
        update.setNickName(req.getNickName());
        update.setEmail(req.getEmail());
        update.setPhone(req.getPhone());
        update.setAvatar(req.getAvatar());
        service.updateById(update);
        SysUser fresh = service.getUser(currentId, null, null);
        service.setDataScope(fresh);
        LoginUtil.updateUser(fresh);
        return R.success(fresh);
    }

    @Operation(summary = "当前用户登录日志")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:user:view")
    @GetMapping("/loginLogs")
    public R loginLogs() {
        LambdaQueryWrapper<SysLog> query = new LambdaQueryWrapper<>();
        query.eq(SysLog::getCreateBy, loginId());
        query.eq(SysLog::getTitle, "用户登录");
        query.orderByDesc(SysLog::getCreateTime);
        query.last("limit 20");
        return R.success(sysLogService.list(query));
    }

}
