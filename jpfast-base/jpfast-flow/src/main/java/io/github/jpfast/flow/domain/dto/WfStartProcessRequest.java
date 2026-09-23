package io.github.jpfast.flow.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * 发起流程请求。
 *
 * @author jpfast
 */
@Data
@Schema(description = "发起流程请求")
public class WfStartProcessRequest {

    @Schema(description = "流程定义 key（process key）")
    private String processKey;

    @Schema(description = "业务主键（如请假单 ID）")
    private String businessKey;

    @Schema(description = "流程名称（可选）")
    private String name;

    @Schema(description = "流程变量（含 assigneeType/assigneeValue 等审批人配置）")
    private Map<String, Object> variables;
}
