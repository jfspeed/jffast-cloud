package cn.jfspeed.system.domain.dto;

import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * 用户导入/导出 Excel 模型
 *
 * @author jffast
 */
@Data
public class SysUserExcel {

    @ExcelProperty("用户名")
    private String userName;

    @ExcelProperty("姓名")
    private String realName;

    @ExcelProperty("手机号")
    private String phone;

    @ExcelProperty("邮箱")
    private String email;

    /**
     * 状态：正常 / 停用（导入时留空按正常处理）
     */
    @ExcelProperty("状态")
    private String stateText;
}
