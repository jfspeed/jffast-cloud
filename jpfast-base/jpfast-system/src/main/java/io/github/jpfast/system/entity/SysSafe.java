package io.github.jpfast.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.github.jpfast.common.data.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;


@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_safe")
public class SysSafe extends BaseEntity {

    @TableId(type = IdType.INPUT)
    private Long id;

    @TableField("pwd_cycle")
    private Integer pwdCycle;

    @TableField("pwd_login_limit")
    private Integer pwdLoginLimit;

    @TableField("idle_time_setting")
    private Integer idleTimeSetting;

}
