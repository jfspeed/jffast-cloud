package cn.jfspeed.system.domain.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * @author jffast
 */
@Data
public class SysRoleMenuResponse implements Serializable {
    private Long roleId;
    private Long menuId;
    private String perms;
}
