package io.github.jpfast.job.annotation;

import java.lang.annotation.*;

@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface JpFastJob {

    String name();

    String params() default "";
}
