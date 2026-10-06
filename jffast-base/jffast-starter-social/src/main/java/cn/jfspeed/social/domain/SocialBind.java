package cn.jfspeed.social.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import cn.jfspeed.common.data.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author jffast
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_social_bind")
public class SocialBind extends BaseEntity {

    @TableField("user_id")
    private Long userId;

    @TableField("provider")
    private String provider;

    @TableField("open_id")
    private String openId;

    @TableField("username")
    private String username;

    @TableField("nickname")
    private String nickname;

    @TableField("avatar_url")
    private String avatarUrl;
}
