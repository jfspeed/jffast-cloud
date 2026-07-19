package io.github.jpfast.file.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 文件存储 Starter 配置属性
 *
 * <pre>
 * jpfast:
 *   file:
 *     storage:
 *       type: local           # 存储类型：local（本地）/ minio（MinIO）
 *       local:
 *         path: upload         # 本地存储目录
 *         access-path: /upload # 访问路径
 *       minio:
 *         endpoint: http://localhost:9000
 *         access-key: minioadmin
 *         secret-key: minioadmin
 *         bucket-name: jpfast  # 桶名称
 * </pre>
 *
 * @author jpfast
 */
@Data
@ConfigurationProperties(prefix = "jpfast.file.storage")
public class FileStorageProperties {

    /** 存储类型：local（本地）/ minio（MinIO），默认 local */
    private String type = "local";

    /** 本地存储配置 */
    private Local local = new Local();

    /** MinIO 存储配置 */
    private Minio minio = new Minio();

    /**
     * 本地存储配置
     */
    @Data
    public static class Local {
        /** 本地存储目录，默认 upload */
        private String path = "upload";
        /** 访问路径，默认 /upload */
        private String accessPath = "/upload";
    }

    /**
     * MinIO 存储配置
     */
    @Data
    public static class Minio {
        /** MinIO 端点地址 */
        private String endpoint;
        /** MinIO Access Key */
        private String accessKey;
        /** MinIO Secret Key */
        private String secretKey;
        /** 桶名称，默认 jpfast */
        private String bucketName = "jpfast";
    }
}
