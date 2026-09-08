package io.github.jpfast.oauth2.client.domain.dto;

import io.github.jpfast.common.core.util.page.PageReq;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(title = "OAuth2客户端接入配置查询请求")
public class OAuth2ClientConfigQueryRequest extends PageReq {

    @Schema(title = "接入名称")
    private String name;
    @Schema(title = "第三方唯一标识")
    private String provider;
}
