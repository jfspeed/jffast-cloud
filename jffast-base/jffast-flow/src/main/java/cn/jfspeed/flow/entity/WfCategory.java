package cn.jfspeed.flow.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import cn.jfspeed.common.data.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 流程分类实体。
 * <p>
 * 用于组织流程定义（一个分类下可挂多个流程定义），
 * Flowable 的 {@code ProcessDefinition.category} 字段存本表的 {@code categoryCode}。
 *
 * @author jffast
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wf_category")
@Schema(description = "流程分类")
public class WfCategory extends BaseEntity {

    @TableField("category_code")
    @Schema(description = "分类编码（如 leave/expense，对应 Flowable process category）")
    private String categoryCode;

    @TableField("category_name")
    @Schema(description = "分类名称")
    private String categoryName;

    @TableField("sort")
    @Schema(description = "排序（asc）")
    private Integer sort;

    @TableField("status")
    @Schema(description = "状态：0=启用，1=禁用")
    private Integer status;

    @TableField("remark")
    @Schema(description = "备注")
    private String remark;
}
