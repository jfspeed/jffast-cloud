package cn.jfspeed.system.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @author jffast
 */
@Data
@Schema(description = "菜单对")
public class SysMenuRequest {
    @Schema(description = "菜单idA")
    private Long menuIdA;
    @Schema(description = "菜单idB")
    private Long menuIdB;
}
