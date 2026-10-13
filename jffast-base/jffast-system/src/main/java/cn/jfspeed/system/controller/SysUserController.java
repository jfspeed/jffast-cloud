/*
 * Copyright 2024-2026 jffast
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package cn.jfspeed.system.controller;


import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.jfspeed.common.security.spi.LoginPolicyProvider;
import cn.jfspeed.common.security.util.PasswordGenerator;
import cn.jfspeed.common.security.util.RSAUtil;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import cn.jfspeed.system.entity.SysLog;
import cn.jfspeed.system.service.SysLogService;
import cn.jfspeed.system.domain.dto.SysPasswordRequest;
import cn.jfspeed.system.domain.dto.SysUserExcel;
import cn.jfspeed.system.domain.dto.SysUserImportResult;
import cn.jfspeed.system.domain.dto.SysUserProfileRequest;
import cn.jfspeed.system.domain.dto.SysUserSaveRequest;
import cn.jfspeed.system.entity.SysDept;
import cn.jfspeed.system.entity.SysRole;
import cn.jfspeed.system.entity.SysTask;
import cn.jfspeed.common.core.base.BaseConstant;
import cn.jfspeed.common.core.config.JfFastSystemProperties;
import cn.jfspeed.redis.util.RedisUtil;
import cn.jfspeed.common.data.base.BaseController;
import cn.jfspeed.common.security.util.LoginUtil;
import cn.jfspeed.common.core.util.page.PageReq;
import cn.jfspeed.system.entity.SysUser;
import cn.jfspeed.file.service.FileStorageService;
import cn.jfspeed.system.service.SysSafeService;
import cn.jfspeed.system.service.SysTaskRunner;
import cn.jfspeed.system.service.SysTaskService;
import cn.jfspeed.system.service.SysUserService;
import cn.jfspeed.excel.util.ExcelUtil;
import cn.jfspeed.log.annotation.SLog;
import cn.jfspeed.security.annotation.DistributedLock;
import cn.jfspeed.security.annotation.Idempotent;
import cn.jfspeed.security.annotation.RateLimit;
import cn.jfspeed.common.security.util.EncryptionUtil;
import cn.jfspeed.common.web.domain.dto.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author jffast
 */
@Slf4j
@RestController
@RequestMapping("/sys/user")
@Tag(name = "用户管理")
public class SysUserController extends BaseController<SysUserService,SysUser> {

    /** 导出行数上限：防止一次导出拖垮内存 */
    private static final int EXPORT_MAX_ROWS = 10000;

    /** 异步导出行数上限 */
    private static final int ASYNC_EXPORT_MAX_ROWS = 100000;

    /** 异步处理批大小（分批转 Excel / 分批入库并回报进度） */
    private static final int ASYNC_BATCH_SIZE = 500;

    @Resource
    private SysSafeService sysSafeService;
    @Resource
    private FileStorageService fileStorageService;
    @Resource
    private SysLogService sysLogService;
    @Resource
    private SysTaskService sysTaskService;
    @Resource
    private SysTaskRunner sysTaskRunner;
    /** 初始密码（jffast.system.init-password）：重置密码写入值 + 新密码禁用值的比对基准 */
    @Resource
    private JfFastSystemProperties jfFastSystemProperties;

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
        List<SysUser> users = service.listAll();
        users.forEach(user -> {
            user.setPassword(null);
            user.setSalt(null);
        });
        return R.success(users);
    }

    @GetMapping("/export")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:user:view")
    @Operation(summary = "导出用户Excel")
    public void export(HttpServletResponse response, @RequestParam Map<String, Object> map) {
        List<SysUser> list = service.listForExport(map, EXPORT_MAX_ROWS);
        List<SysUserExcel> excelList = list.stream().map(user -> {
            SysUserExcel excel = new SysUserExcel();
            excel.setUserName(user.getUserName());
            excel.setRealName(user.getRealName());
            excel.setPhone(user.getPhone());
            excel.setEmail(user.getEmail());
            excel.setStateText(user.getState() != null && user.getState() == 2 ? "停用" : "正常");
            return excel;
        }).collect(Collectors.toList());
        ExcelUtil.export(response, "用户数据.xlsx", excelList, SysUserExcel.class);
    }

    @GetMapping("/import-template")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:user:add")
    @Operation(summary = "导入模板下载")
    public void importTemplate(HttpServletResponse response) {
        ExcelUtil.export(response, "用户导入模板.xlsx", List.of(), SysUserExcel.class);
    }

    @SLog(title = "导入用户")
    @PostMapping("/import")
    @RateLimit(value = "default")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:user:add")
    @Operation(summary = "导入用户Excel（密码为初始密码）")
    public R<SysUserImportResult> importExcel(@RequestParam("file") MultipartFile file) throws IOException {
        List<SysUserExcel> rows = ExcelUtil.read(file.getInputStream(), SysUserExcel.class);
        return R.success(service.importUsers(rows));
    }

    @PostMapping("/export-async")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:user:view")
    @RateLimit(value = "default")
    @Idempotent(expire = 5)
    @Operation(summary = "异步导出用户Excel")
    public R exportAsync(@RequestParam Map<String, Object> map) {
        SysTask task = sysTaskService.createTask("export", "user", "用户异步导出");
        sysTaskRunner.submit(() -> {
            sysTaskService.markRunning(task.getId());
            try {
                List<SysUser> list = service.listForExport(map, ASYNC_EXPORT_MAX_ROWS);
                sysTaskService.markTotal(task.getId(), list.size());
                List<SysUserExcel> excelList = new ArrayList<>(list.size());
                for (int i = 0; i < list.size(); i++) {
                    SysUser user = list.get(i);
                    SysUserExcel excel = new SysUserExcel();
                    excel.setUserName(user.getUserName());
                    excel.setRealName(user.getRealName());
                    excel.setPhone(user.getPhone());
                    excel.setEmail(user.getEmail());
                    excel.setStateText(user.getState() != null && user.getState() == 2 ? "停用" : "正常");
                    excelList.add(excel);
                    if ((i + 1) % ASYNC_BATCH_SIZE == 0) {
                        sysTaskService.markProgress(task.getId(), (i + 1) * 100 / list.size());
                    }
                }
                Path file = sysTaskRunner.taskDir().resolve("export-" + task.getId() + ".xlsx");
                try (OutputStream out = Files.newOutputStream(file)) {
                    ExcelUtil.export(out, excelList, SysUserExcel.class);
                }
                sysTaskService.markSuccess(task.getId(), file.toString(), "用户数据.xlsx", list.size(), list.size(), 0, null);
            } catch (Exception e) {
                log.error("异步导出用户失败", e);
                sysTaskService.markFail(task.getId(), e.getMessage());
            }
        });
        return R.success(task);
    }

    @SLog(title = "异步导入用户")
    @PostMapping("/import-async")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:user:add")
    @RateLimit(value = "default")
    @Idempotent(expire = 5)
    @Operation(summary = "异步导入用户Excel（密码为初始密码）")
    public R importAsync(@RequestParam("file") MultipartFile file) throws IOException {
        SysTask task = sysTaskService.createTask("import", "user", "用户异步导入");
        Path temp = sysTaskRunner.taskDir().resolve("import-" + task.getId() + ".xlsx");
        file.transferTo(temp.toFile());
        sysTaskRunner.submit(() -> {
            sysTaskService.markRunning(task.getId());
            try {
                List<SysUserExcel> rows;
                try (InputStream in = Files.newInputStream(temp)) {
                    rows = ExcelUtil.read(in, SysUserExcel.class);
                }
                sysTaskService.markTotal(task.getId(), rows.size());
                int success = 0;
                int fail = 0;
                StringBuilder failDetail = new StringBuilder();
                for (int start = 0; start < rows.size(); start += ASYNC_BATCH_SIZE) {
                    int end = Math.min(start + ASYNC_BATCH_SIZE, rows.size());
                    SysUserImportResult result = service.importUsers(rows.subList(start, end), start);
                    success += result.getSuccessCount();
                    fail += result.getFailureCount();
                    for (String failure : result.getFailures()) {
                        if (failDetail.length() > 0) {
                            failDetail.append('\n');
                        }
                        failDetail.append(failure);
                    }
                    sysTaskService.markProgress(task.getId(), end * 100 / rows.size());
                }
                sysTaskService.markSuccess(task.getId(), null, null, rows.size(), success, fail,
                        failDetail.length() == 0 ? null : failDetail.toString());
            } catch (Exception e) {
                log.error("异步导入用户失败", e);
                sysTaskService.markFail(task.getId(), e.getMessage());
            } finally {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException e) {
                    log.warn("删除导入临时文件失败：{}", temp, e);
                }
            }
        });
        return R.success(task);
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
        String password = RSAUtil.decryptPwdWithTimestamp(req.getPassword());
        password = EncryptionUtil.getEncryptPassword(password);
        user.setPassword(password);
        service.saveUser(user);
        return R.success();
    }

    @SLog(title = "修改用户")
    @PutMapping("/update")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:user:update")
    @DistributedLock(key = "'user:' + #req.id", expireTime = 10000)
    @Idempotent(expire = 5)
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
    @Idempotent(expire = 5)
    @Operation(summary = "修改密码")
    public R updatePassword(@RequestBody @Validated SysPasswordRequest passwordDto) throws InvalidKeySpecException, NoSuchAlgorithmException {
        // 仅允许修改当前登录用户本人的密码（目标始终为 loginId，请求体 userId 可选且必须一致）
        Long currentId = loginId();
        if (passwordDto.getUserId() != null && !passwordDto.getUserId().equals(currentId)) {
            return R.error("只能修改本人密码");
        }
        String oldPassword = RSAUtil.decryptPwdWithTimestamp(passwordDto.getOldPassword());
        String newPassword = RSAUtil.decryptPwdWithTimestamp(passwordDto.getNewPassword());
        if (StrUtil.isEmpty(oldPassword) || StrUtil.isEmpty(newPassword)){
            return R.error("数据解密失败");
        }
        // 初始密码未配置时（initPassword 为空）跳过该比对——不要对一个可能为 null 的值直接 equals
        String initPassword = jfFastSystemProperties.getInitPassword();
        if (StrUtil.isNotBlank(initPassword) && initPassword.equals(newPassword)){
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
    @Idempotent(expire = 5)
    @Operation(summary = "重置密码（生成随机强口令并在响应中一次性返回）")
    public R resetPassword(@RequestBody @Validated SysPasswordRequest passwordDto) {
        if (passwordDto.getUserId() == null) {
            return R.error("用户ID不能为空");
        }
        SysUser user = service.getById(passwordDto.getUserId());
        if (user == null){
            return R.error("用户不存在");
        }
        // 重置一律生成随机强口令，不再写入 init-password：
        // 否则所有被重置的账号会共用同一个（可能已随仓库公开的）口令，
        // 且重置操作者未必知道该口令已在别处暴露。明文仅在本次响应中返回一次。
        String rawPassword = PasswordGenerator.generate();
        String password = EncryptionUtil.getEncryptPassword(rawPassword);
        UpdateWrapper<SysUser> updateWrapper = new UpdateWrapper<>();
        updateWrapper.set("password", password);
        updateWrapper.set("update_pwd_time", LocalDateTime.now());
        updateWrapper.eq("id",user.getId());
        service.update(updateWrapper);
        // 一次性返回明文，供操作者转告用户；DB 只存加密值
        return R.success(rawPassword);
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
        String imgUrl = fileStorageService.uploadFile("user-file", fileName, file);
        return R.success(imgUrl);
    }

    // 登录态即可：本人头像上传，登录态 + @RateLimit 兜底，故不设权限码
    @SLog(title = "上传头像")
    @PostMapping("/uploadHead")
    @RateLimit(value = "default")
    @Operation(summary = "上传头像")
    public R uploadHead(@RequestParam MultipartFile file) throws IOException {
        String fileName = file.getOriginalFilename();
        String imgUrl = fileStorageService.uploadImgFile("user-avatar", fileName, file);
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
    @Idempotent(expire = 5)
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
