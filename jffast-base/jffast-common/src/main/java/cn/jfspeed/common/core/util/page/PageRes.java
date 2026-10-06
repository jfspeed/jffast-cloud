package cn.jfspeed.common.core.util.page;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author jffast
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Schema(title = "分页结果实体")
public class PageRes<T> {
    @Schema(title = "总条数")
    private Long total;
    @Schema(title = "总页数")
    private Long pages;
    @Schema(title = "当前页数据集合")
    private List<T> list;

}
