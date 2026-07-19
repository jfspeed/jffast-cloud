package io.github.jpfast.system.domain.dto;

import io.github.jpfast.common.core.domain.dto.BaseQueryDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(title = "定时任务查询请求")
public class SysJobQueryRequest extends BaseQueryDTO {

    @Schema(title = "任务名称")
    private String jobName;

    @Schema(title = "任务组名")
    private String jobGroup;

    @Schema(title = "状态（0暂停 1正常）")
    private Integer status;
}
