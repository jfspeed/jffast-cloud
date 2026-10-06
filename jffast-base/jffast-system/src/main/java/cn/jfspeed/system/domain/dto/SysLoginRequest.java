package cn.jfspeed.system.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * @author jffast
 */
@Data
@Schema(description = "用户登录")
public class SysLoginRequest {
    @NotBlank(message = "用户名不能为空")
    @Schema(description = "用户名")
    private String userName;
    @NotBlank(message = "密码不能为空")
    @Schema(description = "密码")
    private String password;

    @Schema(description = "图形验证码（登录失败超过阈值时必填）")
    private String code;

    @Schema(description = "验证码 key（由前端生成，用于关联验证码）")
    private String key;
}
