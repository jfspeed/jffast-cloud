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
import cn.jfspeed.common.data.base.BaseController;
import cn.jfspeed.common.web.domain.dto.R;
import cn.jfspeed.log.annotation.SLog;
import cn.jfspeed.system.domain.dto.SysTaskQueryRequest;
import cn.jfspeed.system.entity.SysTask;
import cn.jfspeed.system.service.SysTaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 异步任务（导入导出）
 *
 * @author jffast
 */
@Slf4j
@RestController
@RequestMapping("/sys/task")
@Tag(name = "异步任务")
public class SysTaskController extends BaseController<SysTaskService, SysTask> {

    @GetMapping("/page")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:task:view")
    @Operation(summary = "异步任务分页列表")
    public R page(SysTaskQueryRequest query) {
        return R.success(service.page(query));
    }

    @GetMapping("/detail/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:task:view")
    @Operation(summary = "根据id获取异步任务")
    public R getById(@PathVariable("id") Long id) {
        return R.success(service.getById(id));
    }

    @GetMapping("/download/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:task:download")
    @Operation(summary = "下载任务结果文件")
    public Object download(@PathVariable("id") Long id, HttpServletResponse response) throws IOException {
        SysTask task = service.getById(id);
        Path file = task == null || StrUtil.isBlank(task.getFilePath()) ? null : Paths.get(task.getFilePath());
        if (file == null || !Files.exists(file)) {
            return R.error("文件不存在或已清理");
        }
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = StrUtil.isNotBlank(task.getFileName()) ? task.getFileName() : "任务结果.xlsx";
        response.setHeader("Content-disposition", "attachment;filename=" + URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("\\+", "%20"));
        try (InputStream in = Files.newInputStream(file); OutputStream out = response.getOutputStream()) {
            in.transferTo(out);
        }
        return null;
    }

    @SLog(title = "删除异步任务")
    @DeleteMapping("/delete/{id}")
    @SaCheckPermission(orRole = BaseConstant.ROLE_SUPER_ADMIN, value = "system:task:delete")
    @Operation(summary = "删除异步任务")
    public R delete(@PathVariable("id") Long id) {
        SysTask task = service.getById(id);
        if (task != null) {
            service.removeById(id);
            if (StrUtil.isNotBlank(task.getFilePath())) {
                try {
                    Files.deleteIfExists(Paths.get(task.getFilePath()));
                } catch (IOException e) {
                    log.warn("删除任务文件失败：{}", task.getFilePath(), e);
                }
            }
        }
        return R.success();
    }
}
