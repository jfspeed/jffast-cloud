package cn.jfspeed.system.domain.dto;

import java.util.List;

import lombok.Data;

/**
 * 用户导入结果：逐行校验，坏行跳过不阻断整体导入
 *
 * @author jffast
 */
@Data
public class SysUserImportResult {

    private int total;

    private int successCount;

    private int failureCount;

    /**
     * 失败明细，格式「第N行：原因」（N 含表头行）
     */
    private List<String> failures;
}
