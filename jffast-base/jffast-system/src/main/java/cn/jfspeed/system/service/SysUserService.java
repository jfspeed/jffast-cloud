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
package cn.jfspeed.system.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.jfspeed.common.core.base.BaseConstant;
import cn.jfspeed.common.core.config.JfFastSystemProperties;
import cn.jfspeed.common.core.exception.BusinessException;
import cn.jfspeed.common.core.util.page.PageReq;
import cn.jfspeed.common.core.util.page.PageRes;
import cn.jfspeed.common.data.base.BaseService;
import cn.jfspeed.common.data.util.page.PageUtil;
import cn.jfspeed.common.security.util.EncryptionUtil;
import cn.jfspeed.security.annotation.DataPermission;
import cn.jfspeed.system.constant.SystemErrorCode;
import cn.jfspeed.system.domain.dto.SysUserExcel;
import cn.jfspeed.system.domain.dto.SysUserImportResult;
import cn.jfspeed.system.entity.SysDept;
import cn.jfspeed.system.entity.SysRole;
import cn.jfspeed.system.entity.SysUser;
import cn.jfspeed.system.entity.SysUserDept;
import cn.jfspeed.system.entity.SysUserRole;
import cn.jfspeed.system.mapper.SysUserDeptMapper;
import cn.jfspeed.system.mapper.SysUserMapper;
import cn.jfspeed.system.mapper.SysUserRoleMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;

/**
 * @author jffast
 */
@Slf4j
@Service
public class SysUserService extends BaseService<SysUserMapper, SysUser>{

    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysRoleService sysRoleService;
    @Resource
    private SysUserDeptMapper sysUserDeptMapper;
    @Resource
    private SysUserRoleMapper sysUserRoleMapper;
    /** 初始密码（jffast.system.init-password）：导入用户写入的默认密码 */
    @Resource
    private JfFastSystemProperties jfFastSystemProperties;

    @Transactional(rollbackFor = Exception.class)
    public void saveUser(SysUser user){
        if (user.getRoleList() != null && !BaseConstant.SUPER_ADMIN.equals(user.getUserName())) {
            user.setRoleId(joinRoleIds(user.getRoleList()));
        }
        if(user.getId()==null){
            this.save(user);
        } else {
            this.updateById(user);
        }

        LambdaQueryWrapper<SysUserDept> deptLambdaQueryWrapper = new LambdaQueryWrapper<>();
        deptLambdaQueryWrapper.eq(SysUserDept::getUserId, user.getId());
        sysUserDeptMapper.delete(deptLambdaQueryWrapper);
        if(CollUtil.isNotEmpty(user.getDeptList())) {
            List<SysUserDept> sysUserDeptList = user.getDeptList().stream().map(dept -> {
                SysUserDept sysUserDept = new SysUserDept();
                sysUserDept.setUserId(user.getId());
                sysUserDept.setDeptId(dept.getId());
                return sysUserDept;
            }).collect(Collectors.toList());
            sysUserDeptMapper.insertBatch(sysUserDeptList);
        }

        if (!BaseConstant.SUPER_ADMIN.equals(user.getUserName())) {
            LambdaQueryWrapper<SysUserRole> roleLambdaQueryWrapper = new LambdaQueryWrapper<>();
            roleLambdaQueryWrapper.eq(SysUserRole::getUserId, user.getId());
            sysUserRoleMapper.delete(roleLambdaQueryWrapper);
            if(CollUtil.isNotEmpty(user.getRoleList())) {
                List<SysUserRole> sysUserRoleList = user.getRoleList().stream().map(role -> {
                    SysUserRole sysUserRole = new SysUserRole();
                    sysUserRole.setUserId(user.getId());
                    sysUserRole.setRoleId(role.getId());
                    return sysUserRole;
                }).collect(Collectors.toList());
                sysUserRoleMapper.insertBatch(sysUserRoleList);
            }

        }
    }

    static String joinRoleIds(List<SysRole> roleList) {
        return roleList.stream()
                .filter(role -> role != null && role.getId() != null)
                .map(role -> String.valueOf(role.getId()))
                .collect(Collectors.joining(","));
    }

    public SysUser getUser(Long id,String name,String phone){
        Map<String,Object> map = new HashMap<>();
        String msg = "用户不存在";
        if (id!=null){
            map.put("id",id);
        }
        if (StrUtil.isNotBlank(name)){
            map.put("userName",name);
        }
        if (StrUtil.isNotBlank(phone)){
            map.put("phone",phone);
            msg = phone+"手机号码不存在或未注册";
        }
        SysUser user = baseMapper.getById(map);
        if (null == user){
            throw new BusinessException(SystemErrorCode.USER_NOT_FOUND.getCode(), msg);
        }

        LambdaQueryWrapper<SysUserRole> roleLambdaQueryWrapper = new LambdaQueryWrapper<>();
        roleLambdaQueryWrapper.eq(SysUserRole::getUserId, user.getId());
        List<Long> roleIds = sysUserRoleMapper.selectList(roleLambdaQueryWrapper)
                .stream().map(t -> t.getRoleId()).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(roleIds)) {
            user.setRoleList(sysRoleService.listByIds(roleIds));
        }

        LambdaQueryWrapper<SysUserDept> deptLambdaQueryWrapper = new LambdaQueryWrapper<>();
        deptLambdaQueryWrapper.eq(SysUserDept::getUserId, user.getId());
        List<Long> deptIds = sysUserDeptMapper.selectList(deptLambdaQueryWrapper)
                .stream().map(t -> t.getDeptId()).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(deptIds)) {
            user.setDeptList(sysDeptService.listByIds(deptIds));
        }
        return user;
    }

    @DataPermission(deptField = "d.id", userField = "u.id")
    public PageRes<SysUser> page(PageReq<Map<String, Object>> pageReq) {
        Map<String,Object> map = pageReq.getQueryBean();

        Object createTimeObj = map.get("createTime");
        if (createTimeObj instanceof List) {
            List<?> timeList = (List<?>) createTimeObj;
            if (timeList.size() >= 2 && timeList.get(0) != null && !"".equals(timeList.get(0))) {
                map.put("beginTime", timeList.get(0));
            }
            if (timeList.size() >= 2 && timeList.get(1) != null && !"".equals(timeList.get(1))) {
                map.put("endTime", timeList.get(1));
            }
        }

        return PageUtil.resultPageMp(baseMapper.page(pageReq.getPage(),map));
    }

    public boolean checkUserNameAndPhone(String userName,String phone,Long id) {
        QueryWrapper<SysUser> queryWrapper = new QueryWrapper();
        if (StrUtil.isNotBlank(userName)){
            queryWrapper.eq("user_name",userName);
        }
        if (StrUtil.isNotBlank(phone)){
            queryWrapper.eq("phone",phone);
        }
        if (id!=null){
            queryWrapper.ne("id",id);
        }
        long count = baseMapper.selectCount(queryWrapper);
        return count > 0;
    }

    /**
     * 全部用户（供 /all 下拉）：与列表同样受数据权限约束，避免越权看到范围外用户
     */
    @DataPermission(deptField = "d.id", userField = "u.id")
    public List<SysUser> listAll() {
        return baseMapper.list(buildQueryParams(null));
    }

    /**
     * 导出用列表：过滤条件与用户列表一致（用户名/姓名/手机号模糊、状态、创建时间范围），
     * 行数上限 maxRows 防止一次导出拖垮内存；与列表同样受数据权限约束
     */
    @DataPermission(deptField = "d.id", userField = "u.id")
    public List<SysUser> listForExport(Map<String, Object> map, int maxRows) {
        Map<String, Object> params = buildQueryParams(map);
        params.put("maxRows", maxRows);
        return baseMapper.list(params);
    }

    /**
     * 归一化查询条件：仅保留非空文本条件，并把 createTime 范围选择器原值折算为 beginTime/endTime。
     * 交给 Mapper 的 {@code list} 查询使用（联表别名 u/d，与数据权限字段一致）。
     */
    private Map<String, Object> buildQueryParams(Map<String, Object> map) {
        Map<String, Object> params = new HashMap<>();
        if (map == null) {
            return params;
        }
        putIfText(params, "userName", map.get("userName"));
        putIfText(params, "realName", map.get("realName"));
        putIfText(params, "phone", map.get("phone"));
        putIfText(params, "state", map.get("state"));

        // 创建时间范围：优先取 beginTime/endTime，其次兼容 createTime 数组（范围选择器原值）
        String beginTime = asText(map.get("beginTime"));
        String endTime = asText(map.get("endTime"));
        Object createTimeObj = map.get("createTime");
        if (createTimeObj instanceof List<?> timeList && timeList.size() >= 2) {
            if (StrUtil.isBlank(beginTime)) {
                beginTime = asText(timeList.get(0));
            }
            if (StrUtil.isBlank(endTime)) {
                endTime = asText(timeList.get(1));
            }
        }
        putIfText(params, "beginTime", beginTime);
        putIfText(params, "endTime", endTime);
        return params;
    }

    private static void putIfText(Map<String, Object> params, String key, Object value) {
        String text = asText(value);
        if (StrUtil.isNotBlank(text)) {
            params.put(key, text);
        }
    }

    private static String asText(Object value) {
        return value == null ? null : value.toString();
    }

    /**
     * 导入用户：逐行校验（用户名必填、文件内不重复、不与库内冲突），坏行跳过并记录原因；
     * 新用户密码统一写入初始密码（jffast.system.init-password）
     */
    @Transactional(rollbackFor = Exception.class)
    public SysUserImportResult importUsers(List<SysUserExcel> rows) {
        return importUsers(rows, 0);
    }

    /**
     * 导入用户（带行号偏移）：分批导入时 rowOffset 为前面已处理的行数，
     * 行号 = rowOffset + i + 2（含表头行）；校验与写库逻辑同单批导入
     */
    @Transactional(rollbackFor = Exception.class)
    public SysUserImportResult importUsers(List<SysUserExcel> rows, int rowOffset) {
        SysUserImportResult result = new SysUserImportResult();
        result.setTotal(rows.size());

        // 初始密码未配置时拒绝导入：不为新用户写入一个可能已随仓库公开的固定口令，
        // 也不静默写入空口令。请先配置 jffast.system.init-password 后重试。
        String initPassword = jfFastSystemProperties.getInitPassword();
        if (StrUtil.isBlank(initPassword)) {
            throw new BusinessException(SystemErrorCode.INIT_PASSWORD_NOT_CONFIGURED.getCode(),
                    "未配置 jffast.system.init-password，无法为导入用户设置初始密码");
        }
        String encryptedInitPassword = EncryptionUtil.getEncryptPassword(initPassword);
        List<String> failures = new ArrayList<>();
        // 文件内去重：user:用户名 / phone:手机号
        Set<String> seen = new HashSet<>();
        int successCount = 0;

        for (int i = 0; i < rows.size(); i++) {
            SysUserExcel row = rows.get(i);
            int rowNo = rowOffset + i + 2; // 表头占第 1 行
            String userName = StrUtil.trimToNull(row.getUserName());
            if (userName == null) {
                failures.add("第" + rowNo + "行：用户名不能为空");
                continue;
            }
            if (!seen.add("user:" + userName)) {
                failures.add("第" + rowNo + "行：用户名重复 " + userName);
                continue;
            }
            String phone = StrUtil.trimToNull(row.getPhone());
            if (phone != null && !seen.add("phone:" + phone)) {
                failures.add("第" + rowNo + "行：手机号重复 " + phone);
                continue;
            }

            LambdaQueryWrapper<SysUser> existQuery = new LambdaQueryWrapper<>();
            existQuery.eq(SysUser::getUserName, userName);
            if (phone != null) {
                existQuery.or(q -> q.eq(SysUser::getPhone, phone));
            }
            if (baseMapper.selectCount(existQuery) > 0) {
                failures.add("第" + rowNo + "行：用户名或手机号已存在");
                continue;
            }

            SysUser user = new SysUser();
            user.setUserName(userName);
            user.setRealName(StrUtil.trimToNull(row.getRealName()));
            user.setPhone(phone);
            user.setEmail(StrUtil.trimToNull(row.getEmail()));
            user.setState(parseStateText(row.getStateText()));
            user.setPassword(encryptedInitPassword);
            saveUser(user);
            successCount++;
        }

        result.setSuccessCount(successCount);
        result.setFailureCount(failures.size());
        result.setFailures(failures);
        return result;
    }

    /**
     * 状态文本解析：「停用 / 禁用 / 2」按停用处理，其余（含空）按正常
     */
    static int parseStateText(String stateText) {
        String value = StrUtil.trimToNull(stateText);
        if (value == null) {
            return 1;
        }
        return "停用".equals(value) || "禁用".equals(value) || "2".equals(value) ? 2 : 1;
    }

    public void setDataScope(SysUser user){
        Map<String,Object> dataScope = new HashMap<>();
        List<SysRole> roleList = user.getRoleList();
        roleList = roleList == null ? new ArrayList<>() : roleList;
        List<Integer> collect = roleList.stream().map(t -> t.getDataScope()).collect(Collectors.toList());

        if (collect.contains(1)) return;

        if (collect.contains(2)){
            Map<String, String> child = sysDeptService.getChildIdAndName(user.getDeptId());
            if (child != null){
                dataScope.put(BaseConstant.DATA_SCOPE_DEPT_PARENT_ID,child.get("id"));
                dataScope.put(BaseConstant.DATA_SCOPE_DEPT_PARENT_NAME,child.get("name"));
            }
        }
        if (collect.contains(4)){
            dataScope.put(BaseConstant.DATA_SCOPE_SELF,user.getId());
        }
        if (collect.contains(5)){
            List<Long> allDeptIds = new ArrayList<>();
            List<String> allDeptNames = new ArrayList<>();
            for (int i = 0; i < collect.size(); i++) {
                if (collect.get(i) == 5) {
                    Long roleId = roleList.get(i).getId();
                    Map<String,Object> query = new HashMap<>();
                    query.put("id",roleId);
                    List<Long> idList = sysDeptService.selectIdListByRoleId(query);
                    if (!idList.isEmpty()) {
                        allDeptIds.addAll(idList);
                        List<SysDept> deptList = sysDeptService.listByIds(idList);
                        List<String> names = deptList.stream().map(SysDept::getDeptName).collect(Collectors.toList());
                        allDeptNames.addAll(names);
                    }
                }
            }
            if (!allDeptNames.isEmpty()) {
                dataScope.put(BaseConstant.DATA_SCOPE_CUSTOM_NAME, StrUtil.join(",", allDeptNames));
            }
            if (!allDeptIds.isEmpty()) {
                dataScope.put(BaseConstant.DATA_SCOPE_CUSTOM_ID, StrUtil.join(",", allDeptIds));
            }
        }
        dataScope.put(BaseConstant.DATA_SCOPE_DEPT_ID,String.valueOf(user.getDeptId()));
        dataScope.put(BaseConstant.DATA_SCOPE_DEPT_NAME,user.getDeptName());
        user.setDataScope(dataScope);
    }
}
