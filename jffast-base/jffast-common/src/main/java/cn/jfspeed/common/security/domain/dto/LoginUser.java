package cn.jfspeed.common.security.domain.dto;

import java.io.Serializable;
import java.util.Map;

import lombok.Data;

/**
 * @author jffast
 */
@Data
public class LoginUser implements Serializable {

    private Long id;
    private String userName;
    private String realName;
    private Long deptId;
    private String roleId;
    private String phone;
    private String email;
    private String nickName;
    private String avatar;
    private Long tenantId;
    private Map<String, Object> dataScope;
    private String isBusinessUser;
}
