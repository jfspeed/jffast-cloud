package io.github.jpfast.file.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import io.github.jpfast.file.service.FileStorageService;
import io.github.jpfast.file.service.LocalFileStorageService;
import io.github.jpfast.file.service.MinIOFileStorageService;
import io.minio.MinioClient;

@AutoConfiguration
@ConditionalOnClass(FileStorageService.class)
@EnableConfigurationProperties(FileStorageProperties.class)
public class JpFastFileAutoConfiguration {

    @Bean
    @ConditionalOnProperty(prefix = "jpfast.file.storage", name = "type", havingValue = "minio", matchIfMissing = false)
    public MinioClient minioClient(FileStorageProperties properties) {
        FileStorageProperties.Minio minio = properties.getMinio();
        return MinioClient.builder()
                .credentials(minio.getAccessKey(), minio.getSecretKey())
                .endpoint(minio.getEndpoint())
                .build();
    }

    @Bean
    @ConditionalOnProperty(prefix = "jpfast.file.storage", name = "type", havingValue = "minio", matchIfMissing = false)
    public MinIOFileStorageService minioFileStorageService(MinioClient minioClient, FileStorageProperties properties) {
        return new MinIOFileStorageService(minioClient, properties);
    }

    @Bean
    @ConditionalOnMissingBean(FileStorageService.class)
    @ConditionalOnProperty(prefix = "jpfast.file.storage", name = "type", havingValue = "local", matchIfMissing = true)
    public LocalFileStorageService localFileStorageService(FileStorageProperties properties) {
        return new LocalFileStorageService(properties);
    }

}
