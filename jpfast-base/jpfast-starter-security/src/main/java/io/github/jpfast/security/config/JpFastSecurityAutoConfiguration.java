package io.github.jpfast.security.config;

import io.github.jpfast.security.aspect.DataPermissionAspect;
import io.github.jpfast.security.aspect.DistributedLockAspect;
import io.github.jpfast.security.aspect.IdempotentAspect;
import io.github.jpfast.security.aspect.RateLimitAspect;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnClass(cn.dev33.satoken.stp.StpInterface.class)
public class JpFastSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public SaTokenConfig saTokenConfig() {
        return new SaTokenConfig();
    }

    @Bean
    @ConditionalOnMissingBean
    public SaTokenStpInterfaceImpl saTokenStpInterfaceImpl() {
        return new SaTokenStpInterfaceImpl();
    }

    @Bean
    @ConditionalOnMissingBean
    public RateLimitAspect rateLimitAspect(RateLimiterRegistry rateLimiterRegistry) {
        return new RateLimitAspect(rateLimiterRegistry);
    }

    @Bean
    @ConditionalOnMissingBean
    public DistributedLockAspect distributedLockAspect() {
        return new DistributedLockAspect();
    }

    @Bean
    @ConditionalOnMissingBean
    public DataPermissionAspect dataPermissionAspect() {
        return new DataPermissionAspect();
    }

    @Bean
    @ConditionalOnMissingBean
    public IdempotentAspect idempotentAspect() {
        return new IdempotentAspect();
    }

}
