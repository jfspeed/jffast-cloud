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
package cn.jfspeed.system.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.util.StrUtil;
import cn.jfspeed.common.core.base.BaseConstant;
import cn.jfspeed.common.core.exception.BusinessException;
import cn.jfspeed.common.data.base.BaseController;
import cn.jfspeed.common.web.domain.dto.R;
import cn.jfspeed.file.service.FileStorageService;
import cn.jfspeed.log.annotation.SLog;
import cn.jfspeed.security.annotation.RateLimit;
import cn.jfspeed.system.domain.dto.SysFileQueryRequest;
import cn.jfspeed.system.entity.SysFile;
import cn.jfspeed.system.service.SysFileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 文件管理（记录由 jffast-starter-file 上传时自动登记）
 *
 * @author jffast
 */
@Slf4j
@RestController
@RequestMapping("/sys/file")
@Tag(name = "文件管理")
public class SysFileController extends BaseController<SysFileService, SysFile> {

    @Resource
    private FileStorageService fileStorageService;

    /** 下载上限（字节），0 表示不限制；大文件下载仍是 byte[] 全量，见 R-09 长期方案 */
    @Value("${jffast.file.download-max-bytes:0}")
    private long downloadMaxBytes;

    @GetMapping("/page")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:file:view")
    @Operation(summary = "文件分页列表")
    public R page(SysFileQueryRequest query) {
        return R.success(service.page(query));
    }

    @GetMapping("/download/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:file:download")
    @Operation(summary = "下载文件")
    public Object download(@PathVariable("id") Long id, HttpServletResponse response) throws IOException {
        SysFile file = service.getById(id);
        if (file == null || StrUtil.isBlank(file.getUrl())) {
            // 直接抛业务异常由全局处理器转成错误状态码；返回 R.error 会写成 HTTP 200，
            // 前端 blob 下载拿到的是看似成功的 JSON 错误体
            throw new BusinessException("文件不存在或已清理");
        }
        if (downloadMaxBytes > 0 && file.getSize() != null && file.getSize() > downloadMaxBytes) {
            throw new BusinessException("文件超过下载上限");
        }
        byte[] content;
        try {
            content = fileStorageService.downloadFile(file.getUrl());
        } catch (Exception e) {
            log.warn("下载文件失败：{}", file.getUrl(), e);
            throw new BusinessException("文件不存在或已清理");
        }
        response.setContentType(StrUtil.isNotBlank(file.getMime()) ? file.getMime() : "application/octet-stream");
        response.setCharacterEncoding("utf-8");
        String fileName = StrUtil.isNotBlank(file.getFileName()) ? file.getFileName() : "file";
        response.setHeader("Content-disposition", "attachment;filename=" + URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("\\+", "%20"));
        try (OutputStream out = response.getOutputStream()) {
            out.write(content);
        }
        return null;
    }

    @SLog(title = "删除文件")
    @DeleteMapping("/delete/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:file:delete")
    @Operation(summary = "删除文件（记录 + 存储文件）")
    public R delete(@PathVariable("id") Long id) {
        deleteOne(id);
        return R.success();
    }

    @SLog(title = "批量删除文件")
    @DeleteMapping("/batch")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:file:delete")
    @RateLimit(value = "default")
    @Operation(summary = "批量删除文件（记录 + 存储文件）")
    public R deleteBatch(@RequestBody List<Long> ids) {
        if (ids != null) {
            ids.forEach(this::deleteOne);
        }
        return R.success();
    }

    private void deleteOne(Long id) {
        SysFile file = service.getById(id);
        if (file == null) {
            return;
        }
        // 先删存储再删记录：顺序反过来时存储删除失败会留下永远无人引用的孤儿文件
        try {
            fileStorageService.delete(file.getUrl());
        } catch (Exception e) {
            log.warn("删除存储文件失败：{}", file.getUrl(), e);
            throw new BusinessException("删除存储文件失败，记录未删除，请稍后重试");
        }
        service.removeById(id);
    }
}
