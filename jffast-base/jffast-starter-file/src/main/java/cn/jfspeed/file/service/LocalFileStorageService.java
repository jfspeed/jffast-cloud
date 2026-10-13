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
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;

/**
 * @author jffast
 */
@Slf4j
public class LocalFileStorageService implements FileStorageService {

    private final FileStorageProperties properties;

    public LocalFileStorageService(FileStorageProperties properties) {
        this.properties = properties;
    }

    private static final String SEPARATOR = "/";

    /**
     * 禁止用户上传的主动内容扩展名：这些文件一旦被同源内联访问，浏览器会执行其中的脚本，
     * 构成存储型 XSS。仅作用于用户上传（{@link #validateFile}）；{@link #uploadHtmlFile}
     * 用于服务端生成的报告/模板，不受此限制。
     */
    private static final Set<String> DANGEROUS_EXTENSIONS = Set.of(
            "html", "htm", "xhtml", "shtml", "svg", "xml", "js", "mjs", "jsx", "swf", "htc", "xsl", "xslt");

    @Override
    public String uploadFile(String prefix, String filename, MultipartFile file) {
        validateFile(file);
        return doUpload(prefix, filename, file);
    }

    @Override
    public String uploadImgFile(String prefix, String filename, MultipartFile file) {
        validateFile(file);
        return doUpload(prefix, filename, file);
    }

    @Override
    public String uploadHtmlFile(String prefix, String filename, InputStream inputStream) {
        String filePath = builderFilePath(prefix, filename);
        try {
            Path targetPath = resolveSafe(filePath);
            Files.createDirectories(targetPath.getParent());
            Files.copy(inputStream, targetPath);
            return properties.getLocal().getAccessPath() + SEPARATOR + filePath;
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

    /**
     * 验证文件
     */
    private void validateFile(MultipartFile file) {
        // 验证文件大小
        if (file.getSize() > properties.getMaxSize()) {
            throw new BusinessException("文件大小超过限制，最大允许 " + (properties.getMaxSize() / 1024 / 1024) + "MB");
        }

        // 验证扩展名：拒绝主动内容（html/svg/js 等），防止上传后被同源内联访问触发存储型 XSS
        String originalName = file.getOriginalFilename();
        if (StrUtil.isNotBlank(originalName)) {
            String normalized = originalName.replace("\\", "/");
            int dot = normalized.lastIndexOf('.');
            if (dot >= 0 && dot < normalized.length() - 1) {
                String ext = normalized.substring(dot + 1).toLowerCase(Locale.ROOT);
                if (DANGEROUS_EXTENSIONS.contains(ext)) {
                    throw new BusinessException("不允许上传该类型文件: " + ext);
                }
            }
        }

        // 验证 MIME 类型（客户端可伪造，仅作辅助校验；真正的防护靠上面的扩展名拒绝 + 响应头 nosniff/CSP）
        if (properties.getAllowedTypes() != null && !properties.getAllowedTypes().isEmpty()) {
            String contentType = file.getContentType();
            if (contentType == null || !isAllowedType(contentType)) {
                throw new BusinessException("文件类型不允许: " + contentType);
            }
        }
    }

    /**
     * 检查文件类型是否允许
     */
    private boolean isAllowedType(String contentType) {
        for (String allowedType : properties.getAllowedTypes()) {
            if (allowedType.endsWith("/*")) {
                // 通配符匹配，如 image/*
                String prefix = allowedType.substring(0, allowedType.length() - 2);
                if (contentType.startsWith(prefix + "/")) {
                    return true;
                }
            } else if (allowedType.contains("*")) {
                // 通配符匹配，如 application/vnd.openxmlformats-officedocument.*
                String prefix = allowedType.substring(0, allowedType.indexOf("*"));
                if (contentType.startsWith(prefix)) {
                    return true;
                }
            } else if (allowedType.equals(contentType)) {
                return true;
            }
        }
        return false;
    }

    private String doUpload(String prefix, String filename, MultipartFile file) {
        String filePath = builderFilePath(prefix, filename);
        try {
            Path targetPath = resolveSafe(filePath);
            Files.createDirectories(targetPath.getParent());
            file.transferTo(targetPath.toFile());
            return properties.getLocal().getAccessPath() + SEPARATOR + filePath;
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
        String relativePath = pathUrl.replace(properties.getLocal().getAccessPath(), "");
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
        return normalized.replaceAll("[^a-zA-Z0-9._\\-]", "_");
    }

    private Path resolveSafe(String relativePath) {
        Path base = Paths.get(properties.getLocal().getPath()).toAbsolutePath().normalize();
        Path target = base.resolve(relativePath).normalize();
        if (!target.startsWith(base)) {
            throw new BusinessException("非法文件路径: " + relativePath);
        }
        return target;
    }
}
