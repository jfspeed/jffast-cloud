package io.github.jpfast.flow.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import io.github.jpfast.common.core.base.BaseConstant;
import io.github.jpfast.common.security.util.LoginUtil;
import io.github.jpfast.common.web.domain.dto.R;
import io.github.jpfast.flow.domain.vo.WfHistoricProcessInstanceVO;
import io.github.jpfast.flow.domain.vo.WfHistoricTaskVO;
import io.github.jpfast.flowable.service.FlowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 历史查询 Controller（已办/历史实例/审批记录）。
 *
 * @author jpfast
 */
@RestController
@RequestMapping("/flow/history")
@Tag(name = "流程历史")
public class WfHistoryController {

    private final FlowService flowService;

    public WfHistoryController(FlowService flowService) {
        this.flowService = flowService;
    }

    @GetMapping("/done/page")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "flow:task:view")
    @Operation(summary = "我的已办任务（分页）")
    public R donePage(@RequestParam(defaultValue = "1") Integer pageNo,
                      @RequestParam(defaultValue = "10") Integer pageSize) {
        String userId = String.valueOf(LoginUtil.getLoginUserId());
        long total = flowService.countDoneTasks(userId);
        // 必须映射为 VO：Flowable 历史实体带着 revision / originalPersistentState 等内部结构，
        // 直接序列化会让前端拿不到扁平字段（见 WfHistoricTaskVO 的 javadoc）
        List<WfHistoricTaskVO> list = flowService.listDoneTasks(userId, (pageNo - 1) * pageSize, pageSize)
                .stream().map(WfHistoricTaskVO::from).toList();
        Map<String, Object> result = new HashMap<>(4);
        result.put("total", total);
        result.put("list", list);
        return R.success(result);
    }

    @GetMapping("/instance/page")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "flow:process:view")
    @Operation(summary = "历史流程实例分页查询")
    public R instancePage(@RequestParam(required = false) String processKey,
                          @RequestParam(required = false) String initiatorUserId,
                          @RequestParam(defaultValue = "1") Integer pageNo,
                          @RequestParam(defaultValue = "10") Integer pageSize) {
        long total = flowService.countHistoricProcessInstances(processKey, initiatorUserId);
        // 这里原先返回的是引擎内部结构（revision / originalPersistentState），必须映射为 VO
        List<WfHistoricProcessInstanceVO> list = flowService.listHistoricProcessInstances(processKey, initiatorUserId,
                        (pageNo - 1) * pageSize, pageSize)
                .stream().map(WfHistoricProcessInstanceVO::from).toList();
        Map<String, Object> result = new HashMap<>(4);
        result.put("total", total);
        result.put("list", list);
        return R.success(result);
    }

    @GetMapping("/instance/{processInstanceId}/tasks")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "flow:process:view")
    @Operation(summary = "流程实例审批历史（任务列表）")
    public R instanceHistory(@PathVariable("processInstanceId") String processInstanceId) {
        // 审批历史抽屉用的就是这份数据，同样必须映射为 VO
        List<WfHistoricTaskVO> list = flowService.listProcessHistory(processInstanceId)
                .stream().map(WfHistoricTaskVO::from).toList();
        return R.success(list);
    }

    @GetMapping("/instance/{processInstanceId}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "flow:process:view")
    @Operation(summary = "历史流程实例详情")
    public R instanceDetail(@PathVariable("processInstanceId") String processInstanceId) {
        return R.success(WfHistoricProcessInstanceVO.from(flowService.getHistoricProcessInstance(processInstanceId)));
    }
}
