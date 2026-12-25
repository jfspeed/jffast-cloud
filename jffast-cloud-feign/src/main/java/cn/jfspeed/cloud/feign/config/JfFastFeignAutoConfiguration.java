package cn.jfspeed.cloud.feign.config;

import cn.jfspeed.cloud.feign.decoder.FeignErrorDecoder;
import cn.jfspeed.cloud.feign.interceptor.FeignUserContextInterceptor;
import org.springframework.beans.factory.annotation.Value;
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
 *
 * @author jffast
 */
@AutoConfiguration
@ConditionalOnClass(FeignClient.class)
public class JfFastFeignAutoConfiguration {

    /**
     * Feign 请求拦截器：将 UserContext 中的用户信息注入到下游请求 Header。
     */
    @Bean
    @ConditionalOnMissingBean
    public FeignUserContextInterceptor feignUserContextInterceptor(
            @Value("${jffast.cloud.internal.sign-secret:}") String signSecret) {
        if (signSecret == null || signSecret.isBlank()) {
            throw new IllegalStateException(
                    "jffast.cloud.internal.sign-secret 未配置：内网 Feign 调用无法签发可信用户头，"
                            + "请通过环境变量 JFFAST_INTERNAL_SIGN_SECRET 提供同一把强随机密钥");
        }
        return new FeignUserContextInterceptor(signSecret);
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
