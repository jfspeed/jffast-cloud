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
@Schema(title = "系统岗位查询请求")
public class SysPostQueryRequest extends PageReq {

    @Schema(title = "岗位编码")
    private String postCode;
    @Schema(title = "岗位名称")
    private String postName;
    @Schema(title = "状态（1正常 0停用）")
    private Integer state;
}
