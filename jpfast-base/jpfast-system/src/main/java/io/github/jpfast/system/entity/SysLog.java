package io.github.jpfast.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import io.github.jpfast.common.data.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_log")
public class SysLog extends BaseEntity {

    @TableField("tenant_id")
    private Long tenantId;

    @TableField("ip")
    private String ip;

    @TableField("title")
    private String title;

    @TableField("method")
    private String method;

    @TableField("info")
    private String info;

    @TableField("state")
    private String state;

    public SysLog(String ip, String title, String method) {
        this.ip = ip;
        this.title = title;
        this.method = method;
    }

    public SysLog() {
    }
}
