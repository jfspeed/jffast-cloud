package cn.jfspeed.demo.entity;

import cn.jfspeed.common.data.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author jffast
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_demo")
@Schema(description = "示例实体")
public class DemoEntity extends BaseEntity {

    @Schema(description = "名称")
    private String name;

    @Schema(description = "描述")
    private String description;
}
