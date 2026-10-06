package cn.jfspeed.common.core.enums;

/**
 * 认证/会话相关错误码（框架级，段位 1000–1099 中与登录态相关的子集）。
 * <p>
 * 放在 common 而非 system：{@code LoginUtil} 位于 common，不能反向依赖 system 模块。
 * system 模块可继续使用 {@code SystemErrorCode}（密码/用户/锁定），码值不得与本枚举冲突。
 *
 * @author jffast
 */
public enum AuthErrorCode implements IErrorCode {

    LOGIN_EXPIRED(1003, "登录失效，请重新登录"),
    NOT_LOGIN(401, "请先登录");

    private final int code;
    private final String msg;

    AuthErrorCode(int code, String msg) {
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
