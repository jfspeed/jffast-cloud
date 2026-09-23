package io.github.jpfast.flow.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * 完成任务请求（审批）。
 *
 * @author jpfast
 */
@Data
@Schema(description = "完成任务请求")
public class WfCompleteTaskRequest {

    @Schema(description = "任务 ID")
    private String taskId;

    @Schema(description = "审批意见")
    private String comment;

    @Schema(description = "流程变量（可含下一节点审批人配置 assigneeType/assigneeValue）")
    private Map<String, Object> variables;
}
