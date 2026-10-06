package cn.jfspeed.file.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import cn.jfspeed.file.service.FileStorageService;
import cn.jfspeed.file.service.LocalFileStorageService;
import cn.jfspeed.file.service.MinIOFileStorageService;
import io.minio.MinioClient;

/**
 * @author jffast
 */
@AutoConfiguration
@ConditionalOnClass(FileStorageService.class)
@EnableConfigurationProperties(FileStorageProperties.class)
public class JfFastFileAutoConfiguration {

    @Bean
    @ConditionalOnProperty(prefix = "jffast.file.storage", name = "type", havingValue = "minio", matchIfMissing = false)
    public MinioClient minioClient(FileStorageProperties properties) {
        FileStorageProperties.Minio minio = properties.getMinio();
        return MinioClient.builder()
                .credentials(minio.getAccessKey(), minio.getSecretKey())
                .endpoint(minio.getEndpoint())
                .build();
    }

    @Bean
    @ConditionalOnProperty(prefix = "jffast.file.storage", name = "type", havingValue = "minio", matchIfMissing = false)
    public MinIOFileStorageService minioFileStorageService(MinioClient minioClient, FileStorageProperties properties) {
        return new MinIOFileStorageService(minioClient, properties);
    }

    @Bean
    @ConditionalOnMissingBean(FileStorageService.class)
    @ConditionalOnProperty(prefix = "jffast.file.storage", name = "type", havingValue = "local", matchIfMissing = true)
    public LocalFileStorageService localFileStorageService(FileStorageProperties properties) {
        return new LocalFileStorageService(properties);
    }

}
