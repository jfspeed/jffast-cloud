
package cn.jfspeed.security.annotation;

import java.lang.annotation.*;

/**
 * 分布式锁注解
 *
 * @author jffast
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DistributedLock {

    /**
     * 锁的key，支持SpEL表达*
     * 例如: "order:#{#orderId}"
     */
    String key();

    /**
     * 锁过期时间（毫秒），默认30*
     */
    long expireTime() default 30000;

    /**
     * 获取锁失败时的提示信*
     */
    String message() default "系统繁忙，请稍后再试";
}