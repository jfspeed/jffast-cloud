package io.github.jpfast.job.lock;

import cn.hutool.core.util.IdUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

/**
 * 基于 Redis 的执行锁（`SET NX PX` + Lua 释放，防误删别人持有的锁）。
 *
 * <p>为什么不直接用 {@code io.github.jpfast.redis.util.RedisUtil#tryLock}：
 * 它在抢锁失败时打 **ERROR** 日志。而"多个副本同时触发同一个 cron 任务、只有一个抢到锁"
 * 是**每次触发都会发生的正常现象**，用 ERROR 记录会把日志刷爆、还会掩盖真正的错误。
 * 这里抢不到锁只记 debug。
 *
 * @author jpfast
 */
@Slf4j
public class RedisJobLock implements JobLock {

    /** 与 RedisUtil 相同的释放语义：只有持有者本人能删 */
    private static final String RELEASE_LUA =
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end";

    private final RedisTemplate<String, Object> redisTemplate;

    public RedisJobLock(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public String tryLock(String key, long ttlMillis) {
        String token = IdUtil.fastSimpleUUID();
        try {
            Boolean ok = redisTemplate.opsForValue().setIfAbsent(key, token, ttlMillis, TimeUnit.MILLISECONDS);
            if (Boolean.TRUE.equals(ok)) {
                log.debug("【定时任务】获取执行锁成功: {}", key);
                return token;
            }
            log.debug("【定时任务】执行锁已被占用，跳过本次执行: {}", key);
            return null;
        } catch (Exception e) {
            // Redis 抖动时**不能**默认放行（那会退化成多副本重复执行），宁可跳过本次
            log.error("【定时任务】获取执行锁异常，跳过本次执行: {}", key, e);
            return null;
        }
    }

    @Override
    public void unlock(String key, String token) {
        try {
            DefaultRedisScript<Long> script = new DefaultRedisScript<>();
            script.setScriptText(RELEASE_LUA);
            script.setResultType(Long.class);
            redisTemplate.execute(script, Collections.singletonList(key), token);
            log.debug("【定时任务】释放执行锁: {}", key);
        } catch (Exception e) {
            // 释放失败无需影响任务结果：TTL 到期会自动清理，只是会多占用一段时间
            log.warn("【定时任务】释放执行锁失败（将由 TTL 兜底）: {}", key, e);
        }
    }
}
