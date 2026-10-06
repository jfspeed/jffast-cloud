package cn.jfspeed.system.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 修改个人资料请求体（仅当前登录用户允许的字段）。
 *
 * @author jffast
 */
@Data
@Schema(description = "个人资料修改请求")
public class SysUserProfileRequest {

    @NotNull(message = "用户 ID 不能为空")
    @Schema(description = "用户 ID（必须为当前登录用户）")
    private Long id;

    @Schema(description = "姓名")
    private String realName;

    @Schema(description = "昵称")
    private String nickName;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "头像 URL")
    private String avatar;
}
