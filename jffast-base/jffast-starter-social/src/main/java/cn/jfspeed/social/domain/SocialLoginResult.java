package cn.jfspeed.social.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @author jffast
 */
@Data
@Schema(title = "社交登录结果")
public class SocialLoginResult {

    @Schema(title = "社交用户信息")
    private SocialUser socialUser;

    @Schema(title = "系统 Token（登录成功时返回")
    private String token;

    @Schema(title = "是否已绑定系统账号")
    private Boolean bound;

    @Schema(title = "绑定的系统用户ID（已绑定时返回")
    private Long userId;

    @Schema(title = "认证成功后前端跳转地址")
    private String targetUri;
}
