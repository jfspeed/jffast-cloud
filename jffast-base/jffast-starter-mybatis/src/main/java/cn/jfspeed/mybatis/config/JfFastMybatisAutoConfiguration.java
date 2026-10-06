package cn.jfspeed.mybatis.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;

import cn.jfspeed.mybatis.handler.AutoFillHandler;
import cn.jfspeed.mybatis.interceptor.BaseFieldInterceptor;
import cn.jfspeed.mybatis.interceptor.DataScopeInnerInterceptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;

/**
 * @author jffast
 */
@AutoConfiguration
@ConditionalOnClass(MybatisPlusInterceptor.class)
public class JfFastMybatisAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public MybatisPlusInterceptor mybatisPlusInterceptor(
            BaseFieldInterceptor baseFieldInterceptor,
            ObjectProvider<DataScopeInnerInterceptor> dataScopeInnerInterceptorProvider) {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(baseFieldInterceptor);
        dataScopeInnerInterceptorProvider.ifAvailable(interceptor::addInnerInterceptor);
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }

    @Bean
    @ConditionalOnMissingBean
    public BaseFieldInterceptor baseFieldInterceptor() {
        return new BaseFieldInterceptor();
    }

    @Bean
    @ConditionalOnMissingBean(MetaObjectHandler.class)
    public AutoFillHandler autoFillHandler() {
        return new AutoFillHandler();
    }

    @Bean
    @ConditionalOnProperty(prefix = "jffast.mybatis.data-scope", name = "enabled", havingValue = "true", matchIfMissing = false)
    public DataScopeInnerInterceptor dataScopeInnerInterceptor() {
        return new DataScopeInnerInterceptor();
    }

}
