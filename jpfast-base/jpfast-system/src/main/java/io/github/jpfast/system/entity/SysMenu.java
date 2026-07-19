package io.github.jpfast.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.github.jpfast.common.data.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_menu")
public class SysMenu extends BaseEntity {

    @TableField("name")
    private String name;

    @TableField("parent_id")
    private Long parentId;

    @TableField("sort")
    private Integer sort;

    @TableField("url")
    private String url;

    @TableField("path")
    private String path;

    @TableField("type")
    private String type;

    @TableField("state")
    private Integer state;

    @TableField("perms")
    private String perms;

    @TableField("visible")
    private Boolean visible;

    @TableField("icon")
    private String icon;

    @TableField("remark")
    private String remark;

    @TableField("active_menu")
    private String activeMenu;

    @TableField(exist = false)
    private List<SysMenu> children = new ArrayList<>();
}
