/*
 * Copyright 2024-2026 jffast
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package cn.jfspeed.security.config;

import cn.jfspeed.security.aspect.DataPermissionAspect;
import cn.jfspeed.security.aspect.DistributedLockAspect;
import cn.jfspeed.security.aspect.IdempotentAspect;
import cn.jfspeed.security.aspect.RateLimitAspect;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * @author jffast
 */
@AutoConfiguration
@ConditionalOnClass(cn.dev33.satoken.stp.StpInterface.class)
@EnableConfigurationProperties(SecurityProperties.class)
public class JfFastSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public SaTokenConfig saTokenConfig(SecurityProperties securityProperties,
                                       ObjectProvider<InternalCallDetector> internalCallDetector,
                                       @org.springframework.beans.factory.annotation.Value("${jffast.swagger.enabled:true}") boolean swaggerEnabled) {
        return new SaTokenConfig(securityProperties, internalCallDetector, swaggerEnabled);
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
