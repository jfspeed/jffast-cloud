/*
 * Copyright 2024-2026 jffast
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package cn.jfspeed.file.service;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.StrUtil;
import cn.jfspeed.common.core.exception.BusinessException;
import cn.jfspeed.file.config.FileStorageProperties;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.LocalDateTime;

/**
 * @author jffast
 */
@Slf4j
public class MinIOFileStorageService implements FileStorageService {

    private final MinioClient minioClient;
    private final FileStorageProperties.Minio minioProperties;

    private static final String SEPARATOR = "/";

    public MinIOFileStorageService(MinioClient minioClient, FileStorageProperties fileStorageProperties) {
        this.minioClient = minioClient;
        this.minioProperties = fileStorageProperties.getMinio();
    }

    public String builderFilePath(String dirPath, String filename) {
        StringBuilder stringBuilder = new StringBuilder(50);
        if (!StrUtil.isEmpty(dirPath)) {
            stringBuilder.append(dirPath).append(SEPARATOR);
        }
        String todayStr = LocalDateTimeUtil.format(LocalDateTime.now(), "yyyyMMdd-HHmmss");
        stringBuilder.append(todayStr).append(SEPARATOR);
        stringBuilder.append(filename);
        return stringBuilder.toString();
    }

    @Override
    public String uploadImgFile(String prefix, String filename, MultipartFile file) {
        String filePath = builderFilePath(prefix, filename);
        try {
            PutObjectArgs putObjectArgs = PutObjectArgs.builder()
                    .object(filePath)
                    .contentType("image/jpg")
                    .bucket(minioProperties.getBucketName())
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .build();
            minioClient.putObject(putObjectArgs);
            StringBuilder urlPath = new StringBuilder();
            urlPath.append(SEPARATOR).append(minioProperties.getBucketName());
            urlPath.append(SEPARATOR);
            urlPath.append(filePath);
            return urlPath.toString();
        } catch (Exception ex) {
            log.error("上传图片失败", ex);
            throw new BusinessException("上传文件失败");
        }
    }

    @Override
    public String uploadFile(String prefix, String filename, MultipartFile file) {
        String filePath = builderFilePath(prefix, filename);
        try {
            PutObjectArgs putObjectArgs = PutObjectArgs.builder()
                    .object(filePath)
                    .contentType(file.getContentType())
                    .bucket(minioProperties.getBucketName())
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .build();
            minioClient.putObject(putObjectArgs);
            StringBuilder urlPath = new StringBuilder();
            urlPath.append(SEPARATOR).append(minioProperties.getBucketName());
            urlPath.append(SEPARATOR);
            urlPath.append(filePath);
            return urlPath.toString();
        } catch (Exception ex) {
            log.error("上传文件失败", ex);
            throw new BusinessException("上传文件失败");
        }
    }

    @Override
    public String uploadHtmlFile(String prefix, String filename, InputStream inputStream) {
        String filePath = builderFilePath(prefix, filename);
        try {
            byte[] bytes = inputStream.readAllBytes();
            PutObjectArgs putObjectArgs = PutObjectArgs.builder()
                    .object(filePath)
                    .contentType("text/html")
                    .bucket(minioProperties.getBucketName())
                    .stream(new ByteArrayInputStream(bytes), bytes.length, -1)
                    .build();
            minioClient.putObject(putObjectArgs);
            StringBuilder urlPath = new StringBuilder();
            urlPath.append(SEPARATOR).append(minioProperties.getBucketName());
            urlPath.append(SEPARATOR);
            urlPath.append(filePath);
            return urlPath.toString();
        } catch (Exception ex) {
            log.error("上传文件失败", ex);
            throw new BusinessException("上传文件失败");
        }
    }

    @Override
    public void delete(String pathUrl) {
        String endpoint = minioProperties.getEndpoint();
        String key = pathUrl.replace(endpoint + SEPARATOR, "");
        int index = key.indexOf(SEPARATOR);
        if (index < 0) {
            throw new BusinessException("无效的文件路径：" + pathUrl);
        }
        String bucket = key.substring(0, index);
        String filePath = key.substring(index + 1);
        RemoveObjectArgs removeObjectArgs = RemoveObjectArgs.builder().bucket(bucket).object(filePath).build();
        try {
            minioClient.removeObject(removeObjectArgs);
        } catch (Exception e) {
            log.error("删除文件失败", e);
            throw new BusinessException("删除文件失败");
        }
    }

    @Override
    public byte[] downloadFile(String pathUrl) {
        String endpoint = minioProperties.getEndpoint();
        String key = pathUrl.replace(endpoint + SEPARATOR, "");
        int index = key.indexOf(SEPARATOR);
        if (index < 0) {
            throw new BusinessException("无效的文件路径：" + pathUrl);
        }
        String bucket = key.substring(0, index);
        String filePath = key.substring(index + 1);
        try (InputStream inputStream = minioClient.getObject(GetObjectArgs.builder().bucket(bucket).object(filePath).build());
             ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
            byte[] buff = new byte[4096];
            int rc;
            while ((rc = inputStream.read(buff)) > 0) {
                byteArrayOutputStream.write(buff, 0, rc);
            }
            return byteArrayOutputStream.toByteArray();
        } catch (Exception e) {
            log.error("下载文件失败", e);
            throw new BusinessException("下载文件失败");
        }
    }
}
