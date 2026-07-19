package io.github.jpfast.common.web.domain.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

@Data
public class ApiPointParam {

    @NotBlank(message = "data参数不能为空")
    private String data;
}
