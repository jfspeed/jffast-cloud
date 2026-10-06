package cn.jfspeed.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 用户部门关联
 *
 * @author jffast
 */
@Data
@TableName("sys_user_dept")
public class SysUserDept {

    // 联合主键字段1：user_id，用@TableId标识
    @TableField(value = "user_id")  // INPUT表示由业务传入*
    private Long userId;

    // 联合主键字段2：dept_id，同样用@TableId标识（关键！*
    @TableField(value = "dept_id")  // 必须设为主键
    private Long deptId;

    public SysUserDept() {}

    public SysUserDept(Long userId, Long deptId) {
        this.userId = userId;
        this.deptId = deptId;
    }
}
