package cn.jfspeed.mybatis.datasource;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 动态数据源名称上下文（ThreadLocal 栈，支持嵌套调用切换后还原）
 *
 * @author jffast
 */
public final class DynamicDataSourceContextHolder {

    private static final ThreadLocal<Deque<String>> CONTEXT = ThreadLocal.withInitial(ArrayDeque::new);

    private DynamicDataSourceContextHolder() {
    }

    public static void push(String name) {
        CONTEXT.get().push(name == null ? "" : name);
    }

    /**
     * 弹出当前层并返回其下仍生效的数据源名（栈空返回 null，路由时按 primary 处理）
     */
    public static String pop() {
        Deque<String> stack = CONTEXT.get();
        if (!stack.isEmpty()) {
            stack.pop();
        }
        return stack.peek();
    }

    /**
     * 当前生效的数据源名，空串/null 表示走 primary
     */
    public static String peek() {
        return CONTEXT.get().peek();
    }

    /**
     * 清理防线程复用残留
     */
    public static void clear() {
        CONTEXT.remove();
    }
}
