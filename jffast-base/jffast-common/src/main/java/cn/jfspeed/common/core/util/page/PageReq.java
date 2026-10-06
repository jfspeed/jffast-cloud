package cn.jfspeed.common.core.util.page;

import cn.hutool.core.convert.Convert;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.BeanUtils;

/**
 * @author jffast
 */
@Getter
@Setter
@Schema(title = "分页查询实体类")
public class PageReq<T>  {
    @Schema(description  = "当前页")
    private Integer pageNo = 1;
    @Schema(description  = "每页的数量")
    private Integer pageSize =10;
    @Schema(
            hidden = true
    )
    private String ascs;
    @Schema(hidden = true)
    private String descs;
    @Schema(hidden = true )
    private T queryBean;

    public PageReq() {

    }
    public PageReq(Integer pageNum, Integer pageSize) {
        this.pageNo = pageNum;
        this.pageSize = pageSize;
    }

    public <T> Page<T> getPage() {
        Page<T> page = new Page(Convert.toLong(this.getPageNo(), 1L), Convert.toLong(this.getPageSize(), 10L));

        return page;
    }

    public void copyQueryBean(Object target) {
        BeanUtils.copyProperties(this.queryBean, target);
    }

}
