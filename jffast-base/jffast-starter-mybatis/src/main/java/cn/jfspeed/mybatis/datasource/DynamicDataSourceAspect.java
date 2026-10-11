package cn.jfspeed.mybatis.datasource;

import java.lang.reflect.Method;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

/**
 * @DS 切面：方法级优先于类级，进入前压栈、退出后弹栈还原（支持嵌套）
 * <p>
 * 顺序高于事务切面，保证取连接前数据源已切换
 *
 * @author jffast
 */
@Aspect
@Order(Ordered.HIGHEST_PRECEDENCE + 100)
public class DynamicDataSourceAspect {

    @Around("@annotation(cn.jfspeed.mybatis.datasource.DS) || @within(cn.jfspeed.mybatis.datasource.DS)")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        DS ds = resolveDs(joinPoint);
        DynamicDataSourceContextHolder.push(ds == null ? "" : ds.value());
        try {
            return joinPoint.proceed();
        } finally {
            DynamicDataSourceContextHolder.pop();
        }
    }

    private DS resolveDs(ProceedingJoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        // 方法级优先
        DS methodDs = method.getAnnotation(DS.class);
        if (methodDs != null) {
            return methodDs;
        }
        // 其次实现类/声明类上的类级
        Class<?> targetClass = joinPoint.getTarget() == null ? method.getDeclaringClass() : joinPoint.getTarget().getClass();
        DS classDs = targetClass.getAnnotation(DS.class);
        if (classDs != null) {
            return classDs;
        }
        return method.getDeclaringClass().getAnnotation(DS.class);
    }
}
