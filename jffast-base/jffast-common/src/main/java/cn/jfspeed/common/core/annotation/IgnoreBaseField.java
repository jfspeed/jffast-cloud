package cn.jfspeed.common.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author jffast
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface IgnoreBaseField {
    boolean tenantId() default false;
    boolean deptId() default false;
    boolean createBy() default false;
    boolean createTime() default false;
    boolean updateBy() default false;
    boolean updateTime() default false;
}
