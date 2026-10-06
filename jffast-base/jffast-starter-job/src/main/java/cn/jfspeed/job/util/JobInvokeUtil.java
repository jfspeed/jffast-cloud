package cn.jfspeed.job.util;

import cn.hutool.core.util.StrUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Method;

/**
 * @author jffast
 */
public class JobInvokeUtil {

    private static final Logger log = LoggerFactory.getLogger(JobInvokeUtil.class);

    public static void invokeMethod(String invokeTarget) throws Exception {
        if (StrUtil.isBlank(invokeTarget)) {
            throw new IllegalArgumentException("调用目标不能为空");
        }
        String beanName;
        String methodName;
        String paramsStr = null;

        int dotIndex = invokeTarget.indexOf('.');
        if (dotIndex < 0) {
            throw new IllegalArgumentException("调用目标格式错误，正确格式: beanName.methodName 或 beanName.methodName(params)");
        }
        beanName = invokeTarget.substring(0, dotIndex);
        String remaining = invokeTarget.substring(dotIndex + 1);

        int parenIndex = remaining.indexOf('(');
        if (parenIndex >= 0) {
            methodName = remaining.substring(0, parenIndex);
            int closeParen = remaining.indexOf(')', parenIndex);
            if (closeParen > parenIndex + 1) {
                paramsStr = remaining.substring(parenIndex + 1, closeParen);
            }
        } else {
            methodName = remaining;
        }

        Object bean = SpringContextHolder.getBean(beanName);
        Method method;
        Object[] args;

        if (StrUtil.isNotBlank(paramsStr)) {
            method = ReflectionUtils.findMethod(bean.getClass(), methodName, String.class);
            if (method == null) {
                throw new NoSuchMethodException(bean.getClass().getName() + "." + methodName + "(String)");
            }
            args = new Object[]{paramsStr};
        } else {
            method = ReflectionUtils.findMethod(bean.getClass(), methodName);
            if (method == null) {
                throw new NoSuchMethodException(bean.getClass().getName() + "." + methodName + "()");
            }
            args = new Object[0];
        }

        ReflectionUtils.makeAccessible(method);
        method.invoke(bean, args);
    }
}
