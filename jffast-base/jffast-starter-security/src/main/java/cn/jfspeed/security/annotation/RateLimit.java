package cn.jfspeed.security.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author jffast
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {

    String value() default "default";

    int maxCount() default 10;

    int seconds() default 60;

    String message() default "请求过于频繁，请稍后再试";
    int fallbackResponseCode() default 429;
}