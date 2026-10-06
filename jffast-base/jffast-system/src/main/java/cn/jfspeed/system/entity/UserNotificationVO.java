package cn.jfspeed.system.entity;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * @author jffast
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(title = "用户通知视图")
public class UserNotificationVO {

    @Schema(title = "通知ID")
    private Long id;

    @Schema(title = "通知标题")
    private String title;

    @Schema(title = "通知内容")
    private String content;

    @Schema(title = "通知类型(system-系统通知,biz-业务通知)")
    private String type;

    @Schema(title = "通知级别(info/warning/error)")
    private String level;

    @Schema(title = "发送人")
    private String sender;

    @Schema(title = "接收人类型")
    private String recipientType;

    @Schema(title = "是否已读(0-未读,1-已读)")
    private Integer isRead;

    @Schema(title = "发送时间")
    private LocalDateTime sendTime;

    @Schema(title = "创建时间")
    private LocalDateTime createTime;
}