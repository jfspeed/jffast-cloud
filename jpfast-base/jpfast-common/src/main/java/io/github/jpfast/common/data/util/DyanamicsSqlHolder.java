package io.github.jpfast.common.data.util;

import java.util.Collection;
import java.util.List;

/**
 * @author zhaoyahui
 * @date 2024/2/26 15:55
 * @desc
 */
public class DyanamicsSqlHolder {

    private static final ThreadLocal<String> sqlThreadLocal = new ThreadLocal<>();

    public static void setSql(String sql) {
        sqlThreadLocal.set(sql);
    }

    /**
     * 清除sql
     */
    public static void clear() {
        sqlThreadLocal.remove();
    }

    /**
     * 获取sql
     *
     * @return
     */
    public static String get() {
        return sqlThreadLocal.get();
    }

}
