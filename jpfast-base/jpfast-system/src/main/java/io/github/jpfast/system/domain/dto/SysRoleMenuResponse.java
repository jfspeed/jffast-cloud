package io.github.jpfast.system.domain.dto;

import lombok.Data;

import java.io.Serializable;

@Data
public class SysRoleMenuResponse implements Serializable {
    private Long roleId;
    private Long menuId;
    private String perms;
}
