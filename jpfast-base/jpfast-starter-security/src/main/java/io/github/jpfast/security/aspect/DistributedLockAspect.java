package io.github.jpfast.security.aspect;

import io.github.jpfast.security.annotation.DistributedLock;
import io.github.jpfast.common.core.exception.BusinessException;
import cn.hutool.extra.spring.SpringUtil;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Aspect
public class DistributedLockAspect {

    private final SpelExpressionParser parser = new SpelExpressionParser();
    private final ParameterNameDiscoverer nameDiscoverer = new DefaultParameterNameDiscoverer();

    @Around("@annotation(distributedLock)")
    public Object around(ProceedingJoinPoint point, DistributedLock distributedLock) throws Throwable {
        String lockKey = buildLockKey(distributedLock.key(), point);
        String requestId = UUID.randomUUID().toString().replace("-", "");
        long expireTime = distributedLock.expireTime();

        boolean lockSuccess = redisTryLock(lockKey, requestId, expireTime);
        if (!lockSuccess) {
            log.warn("获取分布式锁失败，lockKey：{}", lockKey);
            throw new BusinessException(distributedLock.message());
        }

        try {
            return point.proceed();
        } finally {
            boolean releaseSuccess = redisReleaseLock(lockKey, requestId);
            if (!releaseSuccess) {
                log.warn("释放分布式锁失败，lockKey：{}，requestId：{}", lockKey, requestId);
            }
        }
    }

    private boolean redisTryLock(String lockKey, String requestId, long expireTime) {
        try {
            Class<?> redisUtilClass = Class.forName("io.github.jpfast.redis.util.RedisUtil");
            Object redisUtil = SpringUtil.getBean(redisUtilClass);
            Object result = redisUtilClass.getMethod("tryLock", String.class, String.class, long.class, long.class)
                    .invoke(redisUtil, lockKey, requestId, expireTime, 0L);
            return Boolean.TRUE.equals(result);
        } catch (ClassNotFoundException e) {
            log.warn("RedisUtil not available, distributed lock disabled");
            return true;
        } catch (Exception e) {
            log.error("RedisUtil.tryLock failed", e);
            return false;
        }
    }

    private boolean redisReleaseLock(String lockKey, String requestId) {
        try {
            Class<?> redisUtilClass = Class.forName("io.github.jpfast.redis.util.RedisUtil");
            Object redisUtil = SpringUtil.getBean(redisUtilClass);
            Object result = redisUtilClass.getMethod("releaseLock", String.class, String.class)
                    .invoke(redisUtil, lockKey, requestId);
            return Boolean.TRUE.equals(result);
        } catch (ClassNotFoundException e) {
            return true;
        } catch (Exception e) {
            log.error("RedisUtil.releaseLock failed", e);
            return false;
        }
    }

    private String buildLockKey(String key, ProceedingJoinPoint point) {
        MethodSignature signature = (MethodSignature) point.getSignature();
        String className = signature.getDeclaringType().getSimpleName();
        String methodName = signature.getMethod().getName();
        String prefix = className + ":" + methodName + ":";
        return prefix + parseKey(key, point);
    }

    private String parseKey(String key, ProceedingJoinPoint point) {
        if (!key.contains("#")) {
            return key;
        }

        MethodSignature signature = (MethodSignature) point.getSignature();
        String[] parameterNames = nameDiscoverer.getParameterNames(signature.getMethod());
        Object[] args = point.getArgs();

        EvaluationContext context = new StandardEvaluationContext();
        if (parameterNames != null) {
            for (int i = 0; i < parameterNames.length; i++) {
                context.setVariable(parameterNames[i], args[i]);
            }
        }

        Expression expression = parser.parseExpression(key);
        Object value = expression.getValue(context);
        return value != null ? value.toString() : key;
    }
}
