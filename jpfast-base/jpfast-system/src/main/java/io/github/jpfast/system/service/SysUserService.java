package io.github.jpfast.system.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import io.github.jpfast.common.core.base.BaseConstant;
import io.github.jpfast.common.core.exception.BusinessException;
import io.github.jpfast.common.core.util.page.PageReq;
import io.github.jpfast.common.core.util.page.PageRes;
import io.github.jpfast.common.data.base.BaseService;
import io.github.jpfast.common.data.util.page.PageUtil;
import io.github.jpfast.security.annotation.DataPermission;
import io.github.jpfast.system.constant.SystemErrorCode;
import io.github.jpfast.system.entity.SysDept;
import io.github.jpfast.system.entity.SysRole;
import io.github.jpfast.system.entity.SysUser;
import io.github.jpfast.system.entity.SysUserDept;
import io.github.jpfast.system.entity.SysUserRole;
import io.github.jpfast.system.mapper.SysUserDeptMapper;
import io.github.jpfast.system.mapper.SysUserMapper;
import io.github.jpfast.system.mapper.SysUserRoleMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;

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
