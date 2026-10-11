package cn.jfspeed.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import cn.jfspeed.common.data.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文件记录（上传由 jffast-starter-file 自动登记）
 *
 * @author jffast
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_file")
public class SysFile extends BaseEntity {

    /**
     * 原始文件名
     */
    @TableField("file_name")
    private String fileName;

    /**
     * 访问路径/URL
     */
    @TableField("url")
    private String url;

    /**
     * 文件大小（字节）
     */
    @TableField("size")
    private Long size;

    /**
     * MIME 类型
     */
    @TableField("mime")
    private String mime;

    /**
     * 业务类型（上传前缀）
     */
    @TableField("biz_type")
    private String bizType;

    /**
     * 存储类型（local/minio/aliyun-oss/tencent-cos）
     */
    @TableField("storage_type")
    private String storageType;
}
