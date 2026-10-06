package cn.jfspeed.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import cn.jfspeed.common.data.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 通知模板分组实体
 *
 * @author jffast
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_notification_template_group")
@Schema(description = "通知模板分组")
public class SysNotificationTemplateGroup extends BaseEntity {

    @TableField("name")
    @Schema(description = "分组名称")
    private String name;

    @TableField("code")
    @Schema(description = "分组编码")
    private String code;

    @TableField("description")
    @Schema(description = "描述")
    private String description;

    @TableField("status")
    @Schema(description = "状态：0-禁用，1-启用")
    private Integer status;

    @TableField("sort")
    @Schema(description = "排序")
    private Integer sort;
}
