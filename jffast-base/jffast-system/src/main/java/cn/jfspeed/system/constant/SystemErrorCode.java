package cn.jfspeed.system.constant;

import cn.jfspeed.common.core.enums.IErrorCode;

/**
 * 系统模块业务错误码（段位 1000–1099，与 docs/开发规范.md §11 一致）。
 * 新增码请在此登记，禁止在业务代码中再写魔法数字。
 *
 * @author jffast
 */
public enum SystemErrorCode implements IErrorCode {

    PASSWORD_ERROR(1000, "密码错误"),
    USER_NOT_FOUND(1001, "用户不存在"),
    ACCOUNT_DISABLED(1002, "账号已停用"),
    /** 1003 登录失效见 common 的 {@code AuthErrorCode.LOGIN_EXPIRED}（LoginUtil 所在模块） */
    ACCOUNT_LOCKED(1004, "账号锁定中");

    private final int code;
    private final String msg;

    SystemErrorCode(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    @Override
    public int getCode() {
        return code;
    }

    @Override
    public String getMsg() {
        return msg;
    }
}
