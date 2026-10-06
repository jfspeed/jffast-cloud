package cn.jfspeed.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import cn.jfspeed.common.data.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author jffast
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role")
public class SysRole extends BaseEntity {

    @TableField("tenant_id")
    private Long tenantId;

    @TableField("role_key")
    private String roleKey;

    @TableField("role_name")
    private String roleName;

    @TableField("is_open")
    private Boolean isOpen;

    @TableField("data_scope")
    private Integer dataScope;

    @TableField("remark")
    private String remark;

    private transient Long[] menuIds;

    private transient Long[] deptIds;
}
