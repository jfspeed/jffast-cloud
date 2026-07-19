package io.github.jpfast.system.domain.dto;

import io.github.jpfast.common.core.util.page.PageReq;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(title = "系统字典查询请求")
public class SysDictQueryRequest extends PageReq {

    @Schema(title = "名称")
    private String name;
    @Schema(title = "代码")
    private String code;
    @Schema(title = "父id")
    private Long parentId;
}
