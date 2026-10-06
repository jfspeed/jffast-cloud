package cn.jfspeed.system.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 在线用户 VO
 *
 * @author jffast
 */
@Data
@Schema(description = "在线用户")
public class SysOnlineVO {

    @Schema(description = "登录ID")
    private Long loginId;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "用户名")
    private String userName;

    @Schema(description = "昵称")
    private String nickName;

    @Schema(description = "头像")
    private String avatar;

    @Schema(description = "登录IP")
    private String loginIp;

    @Schema(description = "登录时间")
    private String loginTime;

    @Schema(description = "租户ID")
    private Long tenantId;
}
