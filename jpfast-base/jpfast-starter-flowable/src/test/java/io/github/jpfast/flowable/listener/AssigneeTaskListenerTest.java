package io.github.jpfast.flowable.listener;

import io.github.jpfast.flowable.constant.FlowConstant;
import io.github.jpfast.flowable.resolver.AssigneeResolver;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.task.service.delegate.DelegateTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * AssigneeTaskListener 单元测试。
 * <p>
 * 验证任务创建时的审批人解析逻辑：user/role/dept/initiator 四种类型，
 * 单人 → setAssignee，多人 → addCandidateUser。
 *
 * @author jpfast
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AssigneeTaskListenerTest {

    @Mock
    private RuntimeService runtimeService;
    @Mock
    private TaskService taskService;
    @Mock
    private DelegateTask delegateTask;
    @Mock
    private AssigneeResolver assigneeResolver;

    private AssigneeTaskListener listener;
    private AssigneeTaskListener listenerWithoutResolver;

    @BeforeEach
    void setUp() {
        listener = new AssigneeTaskListener(runtimeService, taskService, assigneeResolver);
        listenerWithoutResolver = new AssigneeTaskListener(runtimeService, taskService, null);
        when(delegateTask.getExecutionId()).thenReturn("exec-1");
        when(delegateTask.getId()).thenReturn("task-1");
    }

    @Nested
    @DisplayName("类型=user：直接指定用户")
    class UserType {

        @Test
        @DisplayName("单个用户应 setAssignee")
        void shouldSetAssigneeForSingleUser() {
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_TYPE))
                    .thenReturn(FlowConstant.ASSIGNEE_TYPE_USER);
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_VALUE))
                    .thenReturn("u-100");

            listener.notify(delegateTask);

            verify(taskService).setAssignee("task-1", "u-100");
            verify(taskService, never()).addCandidateUser(anyString(), anyString());
        }

        @Test
        @DisplayName("多个用户应 addCandidateUser")
        void shouldAddCandidateForMultipleUsers() {
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_TYPE))
                    .thenReturn(FlowConstant.ASSIGNEE_TYPE_USER);
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_VALUE))
                    .thenReturn("u-1,u-2,u-3");

            listener.notify(delegateTask);

            verify(taskService).addCandidateUser("task-1", "u-1");
            verify(taskService).addCandidateUser("task-1", "u-2");
            verify(taskService).addCandidateUser("task-1", "u-3");
            verify(taskService, never()).setAssignee(anyString(), anyString());
        }

        @Test
        @DisplayName("value 为空应跳过（不调用任何 TaskService 方法）")
        void shouldSkipWhenValueEmpty() {
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_TYPE))
                    .thenReturn(FlowConstant.ASSIGNEE_TYPE_USER);
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_VALUE))
                    .thenReturn("");

            listener.notify(delegateTask);

            verify(taskService, never()).setAssignee(anyString(), anyString());
            verify(taskService, never()).addCandidateUser(anyString(), anyString());
        }

        @Test
        @DisplayName("value 含空格应 trim")
        void shouldTrimValues() {
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_TYPE))
                    .thenReturn(FlowConstant.ASSIGNEE_TYPE_USER);
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_VALUE))
                    .thenReturn(" u-1 , u-2 ");

            listener.notify(delegateTask);

            verify(taskService).addCandidateUser("task-1", "u-1");
            verify(taskService).addCandidateUser("task-1", "u-2");
        }
    }

    @Nested
    @DisplayName("类型=initiator：发起人自己")
    class InitiatorType {

        @Test
        @DisplayName("应从流程变量 initiatorUserId 解析为单用户")
        void shouldResolveInitiatorFromProcessVar() {
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_TYPE))
                    .thenReturn(FlowConstant.ASSIGNEE_TYPE_INITIATOR);
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_VALUE))
                    .thenReturn(null);
            when(runtimeService.getVariable("exec-1", FlowConstant.VAR_INITIATOR_USER_ID))
                    .thenReturn("u-999");

            listener.notify(delegateTask);

            verify(taskService).setAssignee("task-1", "u-999");
        }

        @Test
        @DisplayName("initiatorUserId 为 null 应跳过")
        void shouldSkipWhenInitiatorNull() {
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_TYPE))
                    .thenReturn(FlowConstant.ASSIGNEE_TYPE_INITIATOR);
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_VALUE))
                    .thenReturn(null);
            when(runtimeService.getVariable("exec-1", FlowConstant.VAR_INITIATOR_USER_ID))
                    .thenReturn(null);

            listener.notify(delegateTask);

            verify(taskService, never()).setAssignee(anyString(), anyString());
        }
    }

    @Nested
    @DisplayName("类型=role/dept：需 AssigneeResolver 实现")
    class RoleDeptType {

        @Test
        @DisplayName("role 类型 + resolver 解析为单用户 → setAssignee")
        void shouldResolveRoleToSingleUser() {
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_TYPE))
                    .thenReturn(FlowConstant.ASSIGNEE_TYPE_ROLE);
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_VALUE))
                    .thenReturn("manager");
            when(assigneeResolver.resolveUserIds(FlowConstant.ASSIGNEE_TYPE_ROLE, "manager"))
                    .thenReturn(List.of("u-1"));

            listener.notify(delegateTask);

            verify(taskService).setAssignee("task-1", "u-1");
        }

        @Test
        @DisplayName("dept 类型 + resolver 解析为多用户 → addCandidateUser")
        void shouldResolveDeptToMultipleUsers() {
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_TYPE))
                    .thenReturn(FlowConstant.ASSIGNEE_TYPE_DEPT);
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_VALUE))
                    .thenReturn("100,200");
            when(assigneeResolver.resolveUserIds(FlowConstant.ASSIGNEE_TYPE_DEPT, "100,200"))
                    .thenReturn(List.of("u-1", "u-2", "u-3"));

            listener.notify(delegateTask);

            verify(taskService).addCandidateUser("task-1", "u-1");
            verify(taskService).addCandidateUser("task-1", "u-2");
            verify(taskService).addCandidateUser("task-1", "u-3");
        }

        @Test
        @DisplayName("resolver 解析为空列表应跳过")
        void shouldSkipWhenResolverReturnsEmpty() {
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_TYPE))
                    .thenReturn(FlowConstant.ASSIGNEE_TYPE_ROLE);
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_VALUE))
                    .thenReturn("nonexistent-role");
            when(assigneeResolver.resolveUserIds(anyString(), anyString()))
                    .thenReturn(Collections.emptyList());

            listener.notify(delegateTask);

            verify(taskService, never()).setAssignee(anyString(), anyString());
            verify(taskService, never()).addCandidateUser(anyString(), anyString());
        }

        @Test
        @DisplayName("无 resolver 时 role 类型应跳过（不抛异常）")
        void shouldSkipRoleWhenNoResolver() {
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_TYPE))
                    .thenReturn(FlowConstant.ASSIGNEE_TYPE_ROLE);
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_VALUE))
                    .thenReturn("manager");

            listenerWithoutResolver.notify(delegateTask);

            verify(taskService, never()).setAssignee(anyString(), anyString());
            verify(taskService, never()).addCandidateUser(anyString(), anyString());
        }
    }

    @Nested
    @DisplayName("边界情况")
    class EdgeCases {

        @Test
        @DisplayName("assigneeType 为 null 应直接返回（不查询 value）")
        void shouldReturnEarlyWhenTypeNull() {
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_TYPE))
                    .thenReturn(null);

            listener.notify(delegateTask);

            verify(runtimeService, never())
                    .getVariable(eq("exec-1"), eq(FlowConstant.EXT_ATTR_ASSIGNEE_VALUE));
            verify(taskService, never()).setAssignee(anyString(), anyString());
        }

        @Test
        @DisplayName("未知类型应跳过")
        void shouldSkipUnknownType() {
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_TYPE))
                    .thenReturn("unknown-type");
            when(runtimeService.getVariable("exec-1", FlowConstant.EXT_ATTR_ASSIGNEE_VALUE))
                    .thenReturn("xxx");

            listener.notify(delegateTask);

            verify(taskService, never()).setAssignee(anyString(), anyString());
            verify(taskService, never()).addCandidateUser(anyString(), anyString());
        }
    }
}
