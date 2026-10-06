package cn.jfspeed.system.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * 系统监控信息
 *
 * @author jffast
 */
@Data
public class MonitorInfo {

    /** 服务器信息 */
    private ServerInfo server;

    /** JVM 信息 */
    private JvmInfo jvm;

    /** 磁盘信息 */
    private List<DiskInfo> disks;
}
