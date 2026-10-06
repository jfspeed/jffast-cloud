package cn.jfspeed.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import cn.jfspeed.common.data.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * @author jffast
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_notification_record")
@Schema(title = "用户通知记录表")
public class SysNotificationRecord extends BaseEntity {

    @Schema(title = "通知ID")
    private Long notificationId;

    @Schema(title = "用户ID")
    private Long userId;

    @Schema(title = "是否已读(0-未读,1-已读)")
    private Integer isRead;

    @Schema(title = "阅读时间")
    private LocalDateTime readTime;
}
