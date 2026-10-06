package cn.jfspeed.system.entity;

import java.util.List;

import cn.jfspeed.common.core.util.page.PageRes;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * @author jffast
 */
@Getter
@Setter
@Schema(title = "通知发送统计响应")
public class NotificationStatRes extends PageRes<NotificationStatVO> {

    @Schema(title = "已读数")
    private Long readCount;

    @Schema(title = "未读数")
    private Long unreadCount;

    public NotificationStatRes(Long total, Long pages, List<NotificationStatVO> list, Long readCount, Long unreadCount) {
        super(total, pages, list);
        this.readCount = readCount;
        this.unreadCount = unreadCount;
    }
}