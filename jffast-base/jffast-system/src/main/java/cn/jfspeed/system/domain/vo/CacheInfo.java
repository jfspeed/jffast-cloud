package cn.jfspeed.system.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * 缓存信息
 *
 * @author jffast
 */
@Data
public class CacheInfo {

    /** 缓存名称 */
    private String cacheName;

    /** 缓存键数量 */
    private long keyCount;

    /** 缓存键列表 */
    private List<String> keys;
}
