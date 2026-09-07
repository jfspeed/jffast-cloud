package io.github.jpfast.cloud.feign.config;

import io.github.jpfast.cloud.feign.decoder.FeignErrorDecoder;
import io.github.jpfast.cloud.feign.interceptor.FeignUserContextInterceptor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Bean;

/**
 * OpenFeign 自动配置。
 * 提供：
 * 1. 用户上下文传递拦截器（X-User-Id / X-User-Sign Header）
 * 2. 统一异常解码器（将下游服务的错误响应转换为 BusinessException）
 */
@AutoConfiguration
@ConditionalOnClass(FeignClient.class)
public class JpFastFeignAutoConfiguration {

    /**
     * Feign 请求拦截器：将 UserContext 中的用户信息注入到下游请求 Header。
     */
    @Bean
    @ConditionalOnMissingBean
    public FeignUserContextInterceptor feignUserContextInterceptor() {
        return new FeignUserContextInterceptor();
    }

    /**
     * Feign 错误解码器：统一处理下游服务返回的错误响应。
     */
    @Bean
    @ConditionalOnMissingBean
    public FeignErrorDecoder feignErrorDecoder() {
        return new FeignErrorDecoder();
    }
}
