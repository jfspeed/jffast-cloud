package io.github.jpfast.log.annotation;

/**
 * @author zhaoyahui
 * @date 2024/1/15 10:14
 * @desc
 */
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface SLog {
    String title() default "";
}
