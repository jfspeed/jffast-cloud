package io.github.jpfast.flow.resolver;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import io.github.jpfast.flowable.constant.FlowConstant;
import io.github.jpfast.flowable.resolver.AssigneeResolver;
import io.github.jpfast.system.entity.SysUser;
import io.github.jpfast.system.service.SysUserService;

/**
 * jpfast 审批人解析器实现。
 * <p>
 * 将 role/dept 类型的审批人配置解析为实际用户 ID 列表：
 * <ul>
 *   <li>{@code role}：value 为角色 ID 列表（逗号分隔）→ 查 sys_user.role_id like roleId 的用户</li>
 *   <li>{@code dept}：value 为部门 ID 列表（逗号分隔）→ 查 sys_user.dept_id in (deptIds) 的用户</li>
 * </ul>
 * SysUser 的 roleId 字段为字符串（可能多角色逗号分隔），用 like 匹配。
 *
 * @author jpfast
 */
@Component
public class JpFastAssigneeResolver implements AssigneeResolver {

    private static final Logger log = LoggerFactory.getLogger(JpFastAssigneeResolver.class);

    private final SysUserService sysUserService;

    public JpFastAssigneeResolver(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    @Override
    public List<String> resolveUserIds(String type, String value) {
        List<String> values = split(value);
        if (values.isEmpty()) {
            return values;
        }
        List<String> userIds = new ArrayList<>();
        if (FlowConstant.ASSIGNEE_TYPE_ROLE.equals(type)) {
            // 按角色查用户：sys_user.role_id 字符串字段，用 like 匹配（兼容多角色逗号分隔）
            // state=1 正常，state=2 停用（见 SysUser/SQL 定义）
            for (String roleId : values) {
                List<SysUser> users = sysUserService.list(new LambdaQueryWrapper<SysUser>()
                        .like(SysUser::getRoleId, roleId)
                        .eq(SysUser::getState, 1));
                for (SysUser user : users) {
                    String uid = String.valueOf(user.getId());
                    if (!userIds.contains(uid)) {
                        userIds.add(uid);
                    }
                }
            }
        } else if (FlowConstant.ASSIGNEE_TYPE_DEPT.equals(type)) {
            // 按部门查用户：sys_user.dept_id = deptId
            List<Long> deptIds = new ArrayList<>();
            for (String deptId : values) {
                try {
                    deptIds.add(Long.parseLong(deptId));
                } catch (NumberFormatException e) {
                    log.warn("部门 ID 格式错误：{}", deptId);
                }
            }
            if (!deptIds.isEmpty()) {
                List<SysUser> users = sysUserService.list(new LambdaQueryWrapper<SysUser>()
                        .in(SysUser::getDeptId, deptIds)
                        .eq(SysUser::getState, 1));
                for (SysUser user : users) {
                    String uid = String.valueOf(user.getId());
                    if (!userIds.contains(uid)) {
                        userIds.add(uid);
                    }
                }
            }
        }
        return userIds;
    }

    private List<String> split(String value) {
        if (value == null || value.trim().isEmpty()) {
            return new ArrayList<>();
        }
        List<String> result = new ArrayList<>();
        for (String part : Arrays.asList(value.split(","))) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }
}
