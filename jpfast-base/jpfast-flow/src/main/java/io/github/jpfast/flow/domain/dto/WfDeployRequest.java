package io.github.jpfast.flow.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 流程部署请求。
 *
 * @author jpfast
 */
@Data
@Schema(description = "流程部署请求")
public class WfDeployRequest {

    @Schema(description = "部署名称")
    private String name;

    @Schema(description = "分类编码（对应 wf_category.category_code）")
    private String category;

    @Schema(description = "BPMN XML 内容（设计器保存或上传文件内容）")
    private String bpmnXml;

    @Schema(description = "资源文件名（如 leave.bpmn20.xml）")
    private String resourceName;
}
