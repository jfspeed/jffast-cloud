package io.github.jpfast.flow.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import io.github.jpfast.common.core.base.BaseConstant;
import io.github.jpfast.common.security.util.LoginUtil;
import io.github.jpfast.common.web.domain.dto.R;
import io.github.jpfast.flow.domain.dto.WfCompleteTaskRequest;
import io.github.jpfast.flowable.service.FlowService;
import io.github.jpfast.log.annotation.SLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务管理 Controller（待办/签收/审批/转办）。
 *
 * @author jpfast
 */
@RestController
@RequestMapping("/flow/task")
@Tag(name = "任务管理")
public class WfTaskController {

    private final FlowService flowService;

    public WfTaskController(FlowService flowService) {
        this.flowService = flowService;
    }

    @GetMapping("/todo/page")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "flow:task:view")
    @Operation(summary = "我的待办任务（分页）")
    public R todoPage(@RequestParam(defaultValue = "1") Integer pageNo,
                      @RequestParam(defaultValue = "10") Integer pageSize) {
        String userId = String.valueOf(LoginUtil.getLoginUserId());
        long total = flowService.countTodoTasks(userId);
        List<?> list = flowService.listTodoTasks(userId, (pageNo - 1) * pageSize, pageSize);
        Map<String, Object> result = new HashMap<>(4);
        result.put("total", total);
        result.put("list", list);
        return R.success(result);
    }

    @GetMapping("/candidate/page")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "flow:task:view")
    @Operation(summary = "我的候选任务（任务池，未签收）")
    public R candidatePage(@RequestParam(defaultValue = "1") Integer pageNo,
                           @RequestParam(defaultValue = "10") Integer pageSize) {
        String userId = String.valueOf(LoginUtil.getLoginUserId());
        long total = flowService.countCandidateTasks(userId);
        List<?> list = flowService.listCandidateTasks(userId, (pageNo - 1) * pageSize, pageSize);
        Map<String, Object> result = new HashMap<>(4);
        result.put("total", total);
        result.put("list", list);
        return R.success(result);
    }

    @SLog(title = "签收任务")
    @PostMapping("/claim/{taskId}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "flow:task:claim")
    @Operation(summary = "签收任务（任务池模式：从候选变为指定办理人）")
    public R claim(@PathVariable("taskId") String taskId) {
        String userId = String.valueOf(LoginUtil.getLoginUserId());
        flowService.claimTask(taskId, userId);
        return R.success();
    }

    @SLog(title = "审批任务")
    @PostMapping("/complete")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "flow:task:complete")
    @Operation(summary = "完成任务（审批）")
    public R complete(@RequestBody WfCompleteTaskRequest request) {
        String userId = String.valueOf(LoginUtil.getLoginUserId());
        flowService.completeTask(request.getTaskId(), userId, request.getComment(), request.getVariables());
        return R.success();
    }

    @SLog(title = "转办任务")
    @PostMapping("/delegate/{taskId}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "flow:task:delegate")
    @Operation(summary = "转办任务")
    public R delegate(@PathVariable("taskId") String taskId,
                      @RequestParam("toUserId") String toUserId) {
        flowService.delegateTask(taskId, toUserId);
        return R.success();
    }

    @GetMapping("/detail/{taskId}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "flow:task:view")
    @Operation(summary = "任务详情")
    public R detail(@PathVariable("taskId") String taskId) {
        return R.success(flowService.getTask(taskId));
    }

    @GetMapping("/history/{processInstanceId}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "flow:task:view")
    @Operation(summary = "任务审批历史（按流程实例）")
    public R taskHistory(@PathVariable("processInstanceId") String processInstanceId) {
        return R.success(flowService.listProcessHistory(processInstanceId));
    }
}
