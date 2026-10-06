package cn.jfspeed.system.domain.vo;

import lombok.Data;

/**
 * 服务器信息
 *
 * @author jffast
 */
@Data
public class ServerInfo {

    /** 操作系统名称 */
    private String osName;

    /** 系统架构 */
    private String osArch;

    /** 服务器 IP */
    private String serverIp;

    /** CPU 核心数 */
    private int cpuCores;

    /** CPU 使用率 */
    private double cpuUsage;

    /** 总内存（MB） */
    private long totalMemory;

    /** 已用内存（MB） */
    private long usedMemory;

    /** 空闲内存（MB） */
    private long freeMemory;

    /** 内存使用率 */
    private double memoryUsage;
}
