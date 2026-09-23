package io.github.jpfast.flowable.service;

import io.github.jpfast.flowable.constant.FlowConstant;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.repository.Deployment;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.flowable.task.api.TaskQuery;
import org.flowable.task.api.history.HistoricTaskInstance;
import org.flowable.task.api.history.HistoricTaskInstanceQuery;
import org.flowable.variable.api.history.HistoricVariableInstance;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 工作流服务门面。
 * <p>
 * 封装 Flowable 的 Repository/Runtime/Task/History 四大核心服务，
 * 业务模块（jpfast-flow）注入此 Bean 即可完成全部工作流操作，
 * 无需直接依赖 Flowable API。
 * <p>
 * 由 {@code FlowableAutoConfiguration} 通过 {@code @Bean} 注册
 * （遵循 Starter 规范：禁止 @Component/@Service 双重注册）。
 *
 * @author jpfast
 */
public class FlowService {

    private final RepositoryService repositoryService;
    private final RuntimeService runtimeService;
    private final TaskService taskService;
    private final HistoryService historyService;

    public FlowService(RepositoryService repositoryService,
                       RuntimeService runtimeService,
                       TaskService taskService,
                       HistoryService historyService) {
        this.repositoryService = repositoryService;
        this.runtimeService = runtimeService;
        this.taskService = taskService;
        this.historyService = historyService;
    }

    // ─── 流程部署 ──────────────────────────────────────

    /**
     * 部署 BPMN XML 字符串。
     */
    public Deployment deploy(String name, String resourceName, String bpmnXml) {
        return repositoryService.createDeployment()
                .name(name)
                .addString(resourceName, bpmnXml)
                .deploy();
    }

    /**
     * 部署 BPMN 输入流。
     */
    public Deployment deploy(String name, String resourceName, InputStream bpmnStream) {
        return repositoryService.createDeployment()
                .name(name)
                .addInputStream(resourceName, bpmnStream)
                .deploy();
    }

    /**
     * 删除部署（级联删除流程实例/任务）。
     */
    public void deleteDeployment(String deploymentId, boolean cascade) {
        repositoryService.deleteDeployment(deploymentId, cascade);
    }

    /**
     * 获取部署的 BPMN XML 内容（用于流程图查看/设计器回显）。
     */
    public String getBpmnXml(String processDefinitionId) {
        try (InputStream in = repositoryService.getProcessModel(processDefinitionId)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("读取 BPMN XML 失败：" + processDefinitionId, e);
        }
    }

    /**
     * 获取流程定义资源图片（PNG/SVG，用于流程图展示）。
     */
    public InputStream getProcessDiagram(String processDefinitionId) {
        return repositoryService.getProcessDiagram(processDefinitionId);
    }

    /**
     * 获取运行中实例的流程图（不含高亮，高亮需前端用 bpmn-js 渲染）。
     */
    public InputStream getInstanceDiagram(String processInstanceId) {
        ProcessInstance instance = runtimeService.createProcessInstanceQuery()
                .processInstanceId(processInstanceId).singleResult();
        if (instance == null || instance.getProcessDefinitionId() == null) {
            return null;
        }
        return repositoryService.getProcessDiagram(instance.getProcessDefinitionId());
    }

    // ─── 流程定义 ──────────────────────────────────────

    /**
     * 分页查询流程定义（最新版本）。
     */
    public List<ProcessDefinition> listProcessDefinitions(String processKey, String categoryName, Integer firstResult, Integer maxResults) {
        var query = repositoryService.createProcessDefinitionQuery()
                .latestVersion()
                .orderByProcessDefinitionKey().asc();
        if (processKey != null && !processKey.isEmpty()) {
            query.processDefinitionKeyLike("%" + processKey + "%");
        }
        if (categoryName != null && !categoryName.isEmpty()) {
            query.processDefinitionCategory(categoryName);
        }
        if (firstResult != null && maxResults != null) {
            return query.listPage(firstResult, maxResults);
        }
        return query.list();
    }

    /**
     * 流程定义总数。
     */
    public long countProcessDefinitions(String processKey, String categoryName) {
        var query = repositoryService.createProcessDefinitionQuery().latestVersion();
        if (processKey != null && !processKey.isEmpty()) {
            query.processDefinitionKeyLike("%" + processKey + "%");
        }
        if (categoryName != null && !categoryName.isEmpty()) {
            query.processDefinitionCategory(categoryName);
        }
        return query.count();
    }

    public ProcessDefinition getProcessDefinition(String processDefinitionId) {
        return repositoryService.getProcessDefinition(processDefinitionId);
    }

    public ProcessDefinition getProcessDefinitionByKey(String processKey) {
        return repositoryService.createProcessDefinitionQuery()
                .processDefinitionKey(processKey)
                .latestVersion()
                .singleResult();
    }

    /**
     * 挂起流程定义（暂停所有实例）。
     */
    public void suspendProcessDefinition(String processDefinitionId) {
        repositoryService.suspendProcessDefinitionById(processDefinitionId, true, null);
    }

    /**
     * 激活流程定义。
     */
    public void activateProcessDefinition(String processDefinitionId) {
        repositoryService.activateProcessDefinitionById(processDefinitionId, true, null);
    }

    // ─── 流程实例 ──────────────────────────────────────

    /**
     * 发起流程。
     *
     * @param processKey      流程定义 key
     * @param businessKey     业务主键（如请假单 ID）
     * @param initiatorUserId 发起人用户 ID（写入流程变量供审批人解析）
     * @param variables       流程变量（含 assigneeType/assigneeValue 等）
     */
    public ProcessInstance startProcess(String processKey, String businessKey, String initiatorUserId, Map<String, Object> variables) {
        if (variables != null) {
            variables.put(FlowConstant.VAR_INITIATOR_USER_ID, initiatorUserId);
        }
        // 设置发起人（Flowable IdentityService 的 setAuthenticatedUserId 会在 startProcessInstanceByKey 时写入 starter 变量）
        return runtimeService.startProcessInstanceByKey(processKey, businessKey, variables);
    }

    /**
     * 分页查询运行中的流程实例。
     */
    public List<ProcessInstance> listProcessInstances(String processKey, String initiatorUserId, Integer firstResult, Integer maxResults) {
        var query = runtimeService.createProcessInstanceQuery()
                .orderByProcessInstanceId().desc();
        if (processKey != null && !processKey.isEmpty()) {
            query.processDefinitionKey(processKey);
        }
        if (initiatorUserId != null && !initiatorUserId.isEmpty()) {
            query.startedBy(initiatorUserId);
        }
        if (firstResult != null && maxResults != null) {
            return query.listPage(firstResult, maxResults);
        }
        return query.list();
    }

    /**
     * 运行中流程实例总数。
     */
    public long countProcessInstances(String processKey, String initiatorUserId) {
        var query = runtimeService.createProcessInstanceQuery();
        if (processKey != null && !processKey.isEmpty()) {
            query.processDefinitionKey(processKey);
        }
        if (initiatorUserId != null && !initiatorUserId.isEmpty()) {
            query.startedBy(initiatorUserId);
        }
        return query.count();
    }

    /**
     * 历史流程实例总数。
     */
    public long countHistoricProcessInstances(String processKey, String initiatorUserId) {
        var query = historyService.createHistoricProcessInstanceQuery();
        if (processKey != null && !processKey.isEmpty()) {
            query.processDefinitionKey(processKey);
        }
        if (initiatorUserId != null && !initiatorUserId.isEmpty()) {
            query.startedBy(initiatorUserId);
        }
        return query.count();
    }

    /**
     * 候选任务总数（任务池模式）。
     */
    public long countCandidateTasks(String userId) {
        return taskService.createTaskQuery().taskCandidateUser(userId).count();
    }

    /**
     * 取消流程实例。
     */
    public void cancelProcessInstance(String processInstanceId, String reason) {
        runtimeService.deleteProcessInstance(processInstanceId, reason);
    }

    /**
     * 挂起流程实例。
     */
    public void suspendProcessInstance(String processInstanceId) {
        runtimeService.suspendProcessInstanceById(processInstanceId);
    }

    // ─── 任务 ──────────────────────────────────────────

    /**
     * 查询待办任务（按办理人）。
     */
    public List<Task> listTodoTasks(String assignee, Integer firstResult, Integer maxResults) {
        TaskQuery query = taskService.createTaskQuery()
                .taskAssignee(assignee)
                .orderByTaskCreateTime().desc();
        if (firstResult != null && maxResults != null) {
            return query.listPage(firstResult, maxResults);
        }
        return query.list();
    }

    /**
     * 查询待办任务（按候选办理人，任务池模式）。
     */
    public List<Task> listCandidateTasks(String userId, Integer firstResult, Integer maxResults) {
        TaskQuery query = taskService.createTaskQuery()
                .taskCandidateUser(userId)
                .orderByTaskCreateTime().desc();
        if (firstResult != null && maxResults != null) {
            return query.listPage(firstResult, maxResults);
        }
        return query.list();
    }

    public long countTodoTasks(String assignee) {
        return taskService.createTaskQuery().taskAssignee(assignee).count();
    }

    /**
     * 签收任务（任务池模式：从候选办理人变为指定办理人）。
     */
    public void claimTask(String taskId, String userId) {
        taskService.claim(taskId, userId);
    }

    /**
     * 完成任务（带审批意见）。
     *
     * @param taskId   任务 ID
     * @param userId   办理人
     * @param comment  审批意见
     * @param variables 流程变量（可含下一节点审批人配置）
     */
    public void completeTask(String taskId, String userId, String comment, Map<String, Object> variables) {
        Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
        if (task == null) {
            throw new IllegalArgumentException("任务不存在或已完成：" + taskId);
        }
        if (comment != null && !comment.isEmpty()) {
            taskService.addComment(taskId, task.getProcessInstanceId(), comment);
        }
        if (variables != null && !variables.isEmpty()) {
            taskService.complete(taskId, variables);
        } else {
            taskService.complete(taskId);
        }
    }

    /**
     * 转办任务。
     */
    public void delegateTask(String taskId, String toUserId) {
        taskService.setAssignee(taskId, toUserId);
    }

    public Task getTask(String taskId) {
        return taskService.createTaskQuery().taskId(taskId).singleResult();
    }

    // ─── 历史 ──────────────────────────────────────────

    /**
     * 查询已办任务（按办理人）。
     */
    public List<HistoricTaskInstance> listDoneTasks(String assignee, Integer firstResult, Integer maxResults) {
        HistoricTaskInstanceQuery query = historyService.createHistoricTaskInstanceQuery()
                .taskAssignee(assignee)
                .finished()
                .orderByHistoricTaskInstanceEndTime().desc();
        if (firstResult != null && maxResults != null) {
            return query.listPage(firstResult, maxResults);
        }
        return query.list();
    }

    public long countDoneTasks(String assignee) {
        return historyService.createHistoricTaskInstanceQuery()
                .taskAssignee(assignee)
                .finished()
                .count();
    }

    /**
     * 查询历史流程实例。
     */
    public List<HistoricProcessInstance> listHistoricProcessInstances(String processKey, String initiatorUserId, Integer firstResult, Integer maxResults) {
        var query = historyService.createHistoricProcessInstanceQuery()
                .orderByProcessInstanceStartTime().desc();
        if (processKey != null && !processKey.isEmpty()) {
            query.processDefinitionKey(processKey);
        }
        if (initiatorUserId != null && !initiatorUserId.isEmpty()) {
            query.startedBy(initiatorUserId);
        }
        if (firstResult != null && maxResults != null) {
            return query.listPage(firstResult, maxResults);
        }
        return query.list();
    }

    /**
     * 查询流程实例的审批历史（任务列表）。
     */
    public List<HistoricTaskInstance> listProcessHistory(String processInstanceId) {
        return historyService.createHistoricTaskInstanceQuery()
                .processInstanceId(processInstanceId)
                .orderByHistoricTaskInstanceStartTime().asc()
                .list();
    }

    public HistoricProcessInstance getHistoricProcessInstance(String processInstanceId) {
        return historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult();
    }

    /**
     * 查询流程实例的发起人用户 ID。
     * <p>
     * 发起人由 {@link #startProcess} 写入流程变量 {@link FlowConstant#VAR_INITIATOR_USER_ID}，
     * 这里从历史变量中读取——流程办结（PROCESS_COMPLETED）后运行时变量已随实例删除，只有历史变量仍可查。
     *
     * @return 发起人用户 ID（字符串形式）；查不到返回 {@code null}
     */
    public String getProcessInitiatorUserId(String processInstanceId) {
        if (processInstanceId == null || processInstanceId.isEmpty()) {
            return null;
        }
        HistoricVariableInstance variable = historyService.createHistoricVariableInstanceQuery()
                .processInstanceId(processInstanceId)
                .variableName(FlowConstant.VAR_INITIATOR_USER_ID)
                .singleResult();
        return variable == null || variable.getValue() == null ? null : String.valueOf(variable.getValue());
    }
}
