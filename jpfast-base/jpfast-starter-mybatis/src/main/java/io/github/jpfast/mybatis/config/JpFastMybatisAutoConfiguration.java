package io.github.jpfast.mybatis.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;

import io.github.jpfast.mybatis.handler.AutoFillHandler;
import io.github.jpfast.mybatis.interceptor.BaseFieldInterceptor;
import io.github.jpfast.mybatis.interceptor.DataScopeInnerInterceptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnClass(MybatisPlusInterceptor.class)
public class JpFastMybatisAutoConfiguration {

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
    @ConditionalOnProperty(prefix = "jpfast.mybatis.data-scope", name = "enabled", havingValue = "true", matchIfMissing = false)
    public DataScopeInnerInterceptor dataScopeInnerInterceptor() {
        return new DataScopeInnerInterceptor();
    }

}
