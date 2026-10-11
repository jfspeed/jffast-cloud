package cn.jfspeed.mybatis.datasource;

import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

/**
 * 动态路由数据源：按 {@link DynamicDataSourceContextHolder} 当前名选择目标数据源，
 * 名为空/未知时回落 primary
 *
 * @author jffast
 */
public class DynamicDataSource extends AbstractRoutingDataSource {

    @Override
    protected Object determineCurrentLookupKey() {
        String name = DynamicDataSourceContextHolder.peek();
        return name == null || name.isEmpty() ? null : name;
    }
}
