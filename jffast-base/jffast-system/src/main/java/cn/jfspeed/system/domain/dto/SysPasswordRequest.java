package cn.jfspeed.system.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * @author jffast
 */
@Data
@Schema(title = "修改密码请求")
public class SysPasswordRequest implements Serializable {
    @NotBlank(message = "旧密码不能为空")
    private String oldPassword;
    @NotBlank(message = "新密码不能为空")
    private String newPassword;
    /** 仅重置密码必填；本人改密可不传，服务端始终以登录态为准 */
    private Long userId;
}
