package cn.jfspeed.cloud.common.context;

/**
 * 当前请求的用户上下文（按线程隔离）。
 * <p>
 * userId 与 userSign 成对出现：{@code userSign} 是网关签发的 {@code X-User-Sign}，
 * 由 {@code UserContextFilter} 验签通过后写入，供 Feign 内部调用透传，保证下游再次验签通过。
 *
 * @author jffast
 */
public class UserContext {

    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> USER_SIGN = new ThreadLocal<>();

    public static void setUserId(Long userId) {
        USER_ID.set(userId);
    }

    public static Long getUserId() {
        return USER_ID.get();
    }

    public static void setUserSign(String userSign) {
        USER_SIGN.set(userSign);
    }

    public static String getUserSign() {
        return USER_SIGN.get();
    }

    public static void clear() {
        USER_ID.remove();
        USER_SIGN.remove();
    }
}