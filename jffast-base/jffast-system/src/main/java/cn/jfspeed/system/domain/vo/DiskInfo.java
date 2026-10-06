package cn.jfspeed.system.domain.vo;

import lombok.Data;

/**
 * 磁盘信息
 *
 * @author jffast
 */
@Data
public class DiskInfo {

    /** 盘符 */
    private String dirName;

    /** 文件系统类型 */
    private String sysTypeName;

    /** 文件类型 */
    private String typeName;

    /** 总大小（GB） */
    private double total;

    /** 已用（GB） */
    private double used;

    /** 可用（GB） */
    private double free;

    /** 使用率 */
    private double usage;
}
