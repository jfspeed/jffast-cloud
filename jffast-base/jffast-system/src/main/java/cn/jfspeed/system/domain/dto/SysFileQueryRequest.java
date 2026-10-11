package cn.jfspeed.system.domain.dto;

import cn.jfspeed.common.core.util.page.PageReq;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author jffast
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(title = "文件记录查询请求")
public class SysFileQueryRequest extends PageReq {

    @Schema(title = "原始文件名（模糊）")
    private String fileName;
    @Schema(title = "业务类型（上传前缀）")
    private String bizType;
    @Schema(title = "存储类型（local/minio/aliyun-oss/tencent-cos）")
    private String storageType;
}
