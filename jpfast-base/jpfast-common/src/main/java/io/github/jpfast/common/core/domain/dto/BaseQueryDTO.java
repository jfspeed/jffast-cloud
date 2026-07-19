package io.github.jpfast.common.core.domain.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * @author zhaoyahui
 * @date 2024/1/29 15:32
 * @desc
 */
@Data
public class BaseQueryDTO implements Serializable {
    private String startTime;
    private String endTime;
}
