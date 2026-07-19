package io.github.jpfast.security.aspect;

import java.lang.reflect.Method;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import io.github.jpfast.common.security.util.LoginUtil;
import io.github.jpfast.redis.util.RedisUtil;
import io.github.jpfast.security.annotation.Idempotent;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 幂等性切面
 * <p>
 * 基于 Redis SETNX 实现，key = idempotent:{userId}:{URI}:{paramsHash}
 */
@Aspect
public class IdempotentAspect {

    private static final String CACHE_PREFIX = "idempotent:";

    @Around("@annotation(io.github.jpfast.security.annotation.Idempotent)")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        Idempotent idempotent = method.getAnnotation(Idempotent.class);

        String key = buildKey(joinPoint);
        if (StrUtil.isEmpty(key)) {
            // 无法生成 key（如未登录场景），直接放行
            return joinPoint.proceed();
        }

        String redisKey = CACHE_PREFIX + key;
        String requestId = "1";
        boolean acquired = RedisUtil.tryLock(redisKey, requestId, idempotent.expire() * 1000L, 0);
        if (!acquired) {
            throw new RuntimeException(idempotent.message());
        }

        try {
            return joinPoint.proceed();
        } catch (Throwable e) {
            // 执行失败时删除 key，允许重试
            RedisUtil.del(redisKey);
            throw e;
        }
    }

    private String buildKey(ProceedingJoinPoint joinPoint) {
        StringBuilder sb = new StringBuilder();

        // 用户 ID
        try {
            Long userId = LoginUtil.getLoginUserId();
            sb.append(userId != null ? userId : "anonymous");
        } catch (Exception e) {
            sb.append("anonymous");
        }

        // URI
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            sb.append(":").append(request.getRequestURI());
        }

        // 参数 hash
        Object[] args = joinPoint.getArgs();
        if (args.length > 0) {
            StringBuilder params = new StringBuilder();
            for (Object arg : args) {
                if (arg != null) {
                    params.append(arg.toString());
                }
            }
            sb.append(":").append(SecureUtil.md5(params.toString()));
        }

        return sb.toString();
    }
}
