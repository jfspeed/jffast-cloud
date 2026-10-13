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
package cn.jfspeed.security.aspect;

import cn.jfspeed.common.core.exception.BusinessException;
import cn.jfspeed.security.annotation.RateLimit;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 接口限流切面单元测试。
 *
 * @author jffast
 */
class RateLimitAspectTest {

    private final RateLimiterRegistry registry = mock(RateLimiterRegistry.class);
    private final RateLimitAspect aspect = new RateLimitAspect(registry);

    static class LimitedService {
        @RateLimit(value = "testLimit", fallbackResponseCode = 429)
        public String limited() {
            return "ok";
        }
    }

    private ProceedingJoinPoint joinPoint() throws Throwable {
        ProceedingJoinPoint point = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(point.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(LimitedService.class.getMethod("limited"));
        when(signature.getDeclaringTypeName()).thenReturn(LimitedService.class.getName());
        return point;
    }

    @Test
    @DisplayName("拿到许可时放行并返回目标方法结果")
    void proceedsWhenPermissionGranted() throws Throwable {
        RateLimiter limiter = mock(RateLimiter.class);
        when(registry.rateLimiter(anyString())).thenReturn(limiter);
        when(limiter.acquirePermission()).thenReturn(true);
        ProceedingJoinPoint point = joinPoint();
        when(point.proceed()).thenReturn("ok");

        assertEquals("ok", aspect.around(point, LimitedService.class.getMethod("limited").getAnnotation(RateLimit.class)));
        verify(point).proceed();
    }

    @Test
    @DisplayName("拿不到许可时抛 fallbackResponseCode 业务异常")
    void throwsWhenPermissionDenied() throws Throwable {
        RateLimiter limiter = mock(RateLimiter.class);
        when(registry.rateLimiter(anyString())).thenReturn(limiter);
        when(limiter.acquirePermission()).thenReturn(false);
        ProceedingJoinPoint point = joinPoint();

        BusinessException ex = assertThrows(BusinessException.class,
                () -> aspect.around(point, LimitedService.class.getMethod("limited").getAnnotation(RateLimit.class)));
        assertEquals(429, ex.getCode());
    }
}
