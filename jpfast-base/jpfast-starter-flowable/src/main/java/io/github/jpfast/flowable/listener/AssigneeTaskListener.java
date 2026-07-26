package io.github.jpfast.flowable.listener;

import io.github.jpfast.flowable.constant.FlowConstant;
import io.github.jpfast.flowable.resolver.AssigneeResolver;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.delegate.TaskListener;
import org.flowable.task.service.delegate.DelegateTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 审批人解析任务监听器。
 * <p>
 * BPMN UserTask 配置：
 * <pre>{@code
 * <userTask id="approveTask" name="审批">
 *   <extensionElements>
 *     <flowable:taskListener event="create" delegateExpression="${assigneeTaskListener}"/>
 *   </extensionElements>
 * </userTask>
 * }</pre>
 * <p>
 * 审批人通过流程变量指定（业务层在发起流程或前置任务完成时写入）：
 * <ul>
 *   <li>{@code assigneeType}=user/role/dept/initiator</li>
 *   <li>{@code assigneeValue}=用户ID/角色key/部门ID（initiator 时忽略）</li>
 * </ul>
 * 单人 → setAssignee；多人 → addCandidateUser（任务池模式）。
 *
 * @author jpfast
 */
public class AssigneeTaskListener implements TaskListener {

    private static final Logger log = LoggerFactory.getLogger(AssigneeTaskListener.class);
    private static final long serialVersionUID = 1L;

    private final RuntimeService runtimeService;
    private final TaskService taskService;
    private final AssigneeResolver assigneeResolver;

    /**
     * 构造器：assigneeResolver 可为 null（仅支持 user/initiator 类型）。
     */
    public AssigneeTaskListener(RuntimeService runtimeService, TaskService taskService, AssigneeResolver assigneeResolver) {
        this.runtimeService = runtimeService;
        this.taskService = taskService;
        this.assigneeResolver = assigneeResolver;
    }

    @Override
    public void notify(DelegateTask delegateTask) {
        String assigneeType = (String) runtimeService.getVariable(delegateTask.getExecutionId(), FlowConstant.EXT_ATTR_ASSIGNEE_TYPE);
        if (assigneeType == null) {
            return;
        }
        String assigneeValue = (String) runtimeService.getVariable(delegateTask.getExecutionId(), FlowConstant.EXT_ATTR_ASSIGNEE_VALUE);
        List<String> userIds = resolve(delegateTask.getExecutionId(), assigneeType, assigneeValue);
        if (userIds.isEmpty()) {
            log.warn("审批人解析为空：type={}, value={}, taskId={}", assigneeType, assigneeValue, delegateTask.getId());
            return;
        }
        if (userIds.size() == 1) {
            taskService.setAssignee(delegateTask.getId(), userIds.get(0));
        } else {
            for (String userId : userIds) {
                taskService.addCandidateUser(delegateTask.getId(), userId);
            }
        }
        log.debug("任务 {} 审批人解析：type={}, userIds={}", delegateTask.getId(), assigneeType, userIds);
    }

    private List<String> resolve(String executionId, String type, String value) {
        switch (type) {
            case FlowConstant.ASSIGNEE_TYPE_INITIATOR:
                String initiatorId = (String) runtimeService.getVariable(executionId, FlowConstant.VAR_INITIATOR_USER_ID);
                return initiatorId == null ? Collections.emptyList() : Collections.singletonList(initiatorId);
            case FlowConstant.ASSIGNEE_TYPE_USER:
                return split(value);
            case FlowConstant.ASSIGNEE_TYPE_ROLE:
            case FlowConstant.ASSIGNEE_TYPE_DEPT:
                if (assigneeResolver == null) {
                    log.warn("审批人类型 {} 需要 AssigneeResolver 实现，容器未注册，跳过", type);
                    return Collections.emptyList();
                }
                return assigneeResolver.resolveUserIds(type, value);
            default:
                log.warn("未知审批人类型：{}", type);
                return Collections.emptyList();
        }
    }

    private List<String> split(String value) {
        if (value == null || value.trim().isEmpty()) {
            return Collections.emptyList();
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
