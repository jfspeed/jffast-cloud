package io.github.jpfast.system.domain.dto;

import io.github.jpfast.common.core.domain.dto.BaseQueryDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(title = "日志查询请求")
public class SysLogQueryRequest extends BaseQueryDTO {
    @Schema(title = "ip")
    private String ip;

    @Schema(title = "标题")
    private String title;
    @Schema(title = "")
    private String info;
    @Schema(title = "")
    private String method;

    @Schema(title = "创建者用户名")
    private String createByName;

    @Schema(title = "状态")
    private String state;

    public SysLogQueryRequest(String ip, String title, String method) {
        this.ip = ip;
        this.title = title;
        this.method = method;
    }

    public SysLogQueryRequest() {}
}
