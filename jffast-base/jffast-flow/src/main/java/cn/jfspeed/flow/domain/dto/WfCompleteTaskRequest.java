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
package cn.jfspeed.flow.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * 完成任务请求（审批）。
 *
 * @author jffast
 */
@Data
@Schema(description = "完成任务请求")
public class WfCompleteTaskRequest {

    @Schema(description = "任务 ID")
    private String taskId;

    @Schema(description = "审批意见")
    private String comment;

    @Schema(description = "流程变量（可含下一节点审批人配置 assigneeType/assigneeValue）")
    private Map<String, Object> variables;
}
