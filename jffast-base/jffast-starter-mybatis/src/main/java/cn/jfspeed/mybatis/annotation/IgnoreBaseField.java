package cn.jfspeed.mybatis.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记实体类中哪些 BaseEntity 字段在数据库表中不存在。
 * 标注后，自动填充、租户拦截、数据权限拦截、SQL生成均会跳过这些字段。
 *
 * <pre>
 * &#64;IgnoreBaseField(deptId = true)
 * public class LearnSubjects extends BaseEntity { ... }
 * </pre>
 *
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