package cn.jfspeed.system.domain.vo;

import lombok.Data;

import java.util.Map;

/**
 * Redis 信息
 *
 * @author jffast
 */
@Data
public class RedisInfo {

    /** Redis 版本 */
    private String redisVersion;

    /** 运行模式 */
    private String mode;

    /** 端口 */
    private String port;

    /** 客户端数量 */
    private long connectedClients;

    /** 运行时间（秒） */
    private long uptimeInSeconds;

    /** 运行时间（格式化） */
    private String uptimeStr;

    /** 使用内存 */
    private long usedMemory;

    /** 使用内存（格式化） */
    private String usedMemoryHuman;

    /** AOF 是否开启 */
    private String aofEnabled;

    /** RDB 是否成功 */
    private String rdbLastBgsaveStatus;

    /** Key 数量 */
    private long dbKeys;

    /** 网络输入（Redis INFO 返回浮点值，如 3.79） */
    private double instantaneousInputKbps;

    /** 网络输出（Redis INFO 返回浮点值，如 3.79） */
    private double instantaneousOutputKbps;
}
