package cn.jfspeed.system.domain.dto;

import cn.jfspeed.common.core.util.page.PageReq;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author jffast
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(title = "系统异步任务查询请求")
public class SysTaskQueryRequest extends PageReq {

    @Schema(title = "任务标题")
    private String title;
    @Schema(title = "任务类型（export导出 / import导入）")
    private String taskType;
    @Schema(title = "业务类型（user用户）")
    private String bizType;
    @Schema(title = "状态（0待处理 1进行中 2已完成 3失败）")
    private Integer status;
}
