package cn.jfspeed.mybatis.datasource;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 动态数据源切换注解（仅在 jffast.datasource.dynamic.enabled=true 时生效）
 * <p>
 * 标在类或方法上，方法级优先于类级；不标注则使用 primary 数据源：
 * <pre>
 * &#064;DS("slave1")
 * public List&lt;SysUser&gt; listFromSlave() { ... }
 * </pre>
 *
 * @author jffast
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface DS {

    /**
     * 数据源名称（jffast.datasource.dynamic.datasource 下的 key），空串表示 primary
     */
    String value() default "";
}
