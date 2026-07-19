package io.github.jpfast.file.service;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.StrUtil;
import io.github.jpfast.common.core.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;

@Slf4j
public class LocalFileStorageService implements FileStorageService {

    @Value("${storage.local.path:upload}")
    private String basePath;

    @Value("${storage.local.access-path:/upload}")
    private String accessPath;

    private static final String SEPARATOR = "/";

    @Override
    public String uploadFile(String prefix, String filename, MultipartFile file) {
        return doUpload(prefix, filename, file);
    }

    @Override
    public String uploadImgFile(String prefix, String filename, MultipartFile file) {
        return doUpload(prefix, filename, file);
    }

    @Override
    public String uploadHtmlFile(String prefix, String filename, InputStream inputStream) {
        String filePath = builderFilePath(prefix, filename);
        try {
            Path targetPath = resolveSafe(filePath);
            Files.createDirectories(targetPath.getParent());
            Files.copy(inputStream, targetPath);
            return accessPath + SEPARATOR + filePath;
        } catch (IOException e) {
            log.error("上传文件失败", e);
            throw new BusinessException("上传文件失败");
        }
    }

    @Override
    public void delete(String pathUrl) {
        String relativePath = extractRelativePath(pathUrl);
        try {
            Path targetPath = resolveSafe(relativePath);
            Files.deleteIfExists(targetPath);
        } catch (IOException e) {
            log.error("删除文件失败", e);
            throw new BusinessException("删除文件失败");
        }
    }

    @Override
    public byte[] downloadFile(String pathUrl) {
        String relativePath = extractRelativePath(pathUrl);
        try {
            Path targetPath = resolveSafe(relativePath);
            return Files.readAllBytes(targetPath);
        } catch (IOException e) {
            log.error("下载文件失败", e);
            throw new BusinessException("下载文件失败");
        }
    }

    private String doUpload(String prefix, String filename, MultipartFile file) {
        String filePath = builderFilePath(prefix, filename);
        try {
            Path targetPath = resolveSafe(filePath);
            Files.createDirectories(targetPath.getParent());
            file.transferTo(targetPath.toFile());
            return accessPath + SEPARATOR + filePath;
        } catch (IOException e) {
            log.error("上传文件失败", e);
            throw new BusinessException("上传文件失败");
        }
    }

    private String builderFilePath(String dirPath, String filename) {
        StringBuilder sb = new StringBuilder(50);
        if (StrUtil.isNotEmpty(dirPath)) {
            sb.append(dirPath).append(SEPARATOR);
        }
        String todayStr = LocalDateTimeUtil.format(LocalDateTime.now(), "yyyyMMdd-HHmmss");
        sb.append(todayStr).append(SEPARATOR);
        sb.append(sanitizeFilename(filename));
        return sb.toString();
    }

    private String extractRelativePath(String pathUrl) {
        String relativePath = pathUrl.replace(accessPath, "");
        if (relativePath.startsWith(SEPARATOR)) {
            relativePath = relativePath.substring(1);
        }
        return relativePath;
    }

    private String sanitizeFilename(String filename) {
        if (StrUtil.isBlank(filename)) {
            throw new BusinessException("文件名不能为空");
        }
        String normalized = filename.replace("\\", "/");
        if (normalized.contains("..") || normalized.contains("/")) {
            throw new BusinessException("文件名非法: " + filename);
        }
        return filename;
    }

    private Path resolveSafe(String relativePath) {
        Path base = Paths.get(basePath).toAbsolutePath().normalize();
        Path target = base.resolve(relativePath).normalize();
        if (!target.startsWith(base)) {
            throw new BusinessException("非法文件路径: " + relativePath);
        }
        return target;
    }
}
