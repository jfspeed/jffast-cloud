package cn.jfspeed.social.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @author jffast
 */
@Data
@Schema(title = "社交用户信息")
public class SocialUser {

    @Schema(title = "社交平台标识")
    private String provider;

    @Schema(title = "社交平台用户ID")
    private String openId;

    @Schema(title = "用户名")
    private String username;

    @Schema(title = "昵称")
    private String nickname;

    @Schema(title = "头像URL")
    private String avatarUrl;

    @Schema(title = "邮箱")
    private String email;

    @Schema(title = "原始用户信息（JSON）")
    private String rawUserInfo;
}
