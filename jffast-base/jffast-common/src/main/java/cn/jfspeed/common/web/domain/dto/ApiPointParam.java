package cn.jfspeed.common.web.domain.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * @author jffast
 */
@Data
public class ApiPointParam {

    @NotBlank(message = "data参数不能为空")
    private String data;
}
