package cn.jfspeed.web.util;

/**
 * XSS 过滤工具类。
 * <p>
 * 供 {@link cn.jfspeed.web.filter.XssHttpServletRequestWrapper} 使用，
 * 仅对 form/query/header 等表单参数做轻量级 HTML 实体转义，避免破坏 JSON 请求体中的正常字符。
 * </p>
 *
 * @author jffast
 */
public class XssUtil {

    private XssUtil() {
    }

    /**
     * 清理字符串中的 XSS 风险字符，替换为 HTML 实体。
     *
     * <p>仅转义 {@code < > &}，保留 {@code " ' ( )} 等正常字符，防止过度转义破坏业务数据。</p>
     *
     * @param value 原始字符串
     * @return 清理后的字符串；null/空串原样返回
     */
    public static String clean(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }

        value = value.replace("&", "&amp;");
        value = value.replace("<", "&lt;");
        value = value.replace(">", "&gt;");

        return value;
    }
}
