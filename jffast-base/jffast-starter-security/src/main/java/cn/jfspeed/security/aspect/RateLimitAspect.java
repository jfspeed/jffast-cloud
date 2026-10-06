package cn.jfspeed.security.aspect;

import cn.jfspeed.security.annotation.RateLimit;
import cn.jfspeed.common.core.exception.BusinessException;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

/**
 * @author jffast
 */
@Slf4j
@Aspect
@RequiredArgsConstructor
public class RateLimitAspect {

    private final RateLimiterRegistry rateLimiterRegistry;

    @Around("@annotation(rateLimit)")
    public Object around(ProceedingJoinPoint point, RateLimit rateLimit) throws Throwable {
        RateLimiter rateLimiter = rateLimiterRegistry.rateLimiter(rateLimit.value());

        MethodSignature signature = (MethodSignature) point.getSignature();

        if (!rateLimiter.acquirePermission()) {
            log.warn("接口限流触发: {}.{}", signature.getDeclaringTypeName(), signature.getMethod().getName());
            throw new BusinessException(rateLimit.fallbackResponseCode(), "访问过于频繁，请稍后再试");
        }

        return point.proceed();
    }
}