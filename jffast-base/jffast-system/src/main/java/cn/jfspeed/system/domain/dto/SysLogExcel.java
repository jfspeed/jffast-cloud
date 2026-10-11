package cn.jfspeed.system.domain.dto;

import java.time.LocalDateTime;

import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * 系统日志 Excel 导出 DTO。
 * <p>
 * 操作/登录日志共用 {@code sys_log}，导出时按查询条件过滤；操作人名称由
 * {@code create_by} 反查用户表后填入。
 *
 * @author jffast
 */
@Data
public class SysLogExcel {

    @ExcelProperty("日志标题")
    private String title;

    @ExcelProperty("操作人")
    private String createByName;

    @ExcelProperty("请求方式")
    private String method;

    @ExcelProperty("请求URI")
    private String requestUri;

    @ExcelProperty("操作IP")
    private String ip;

    @ExcelProperty("日志状态")
    private String stateText;

    @ExcelProperty("日志级别")
    private String level;

    @ExcelProperty("执行时长(毫秒)")
    private Long duration;

    @ExcelProperty("日志内容")
    private String info;

    @ExcelProperty("操作时间")
    private LocalDateTime createTime;
}
