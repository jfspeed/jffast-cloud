package io.github.jpfast.job.lock;

import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 无 Redis 时的兜底实现：**只在单个 JVM 内**互斥。
 *
 * <p>它只能防止"同一进程里同一任务被并发触发"，**不能**阻止同一服务的多个副本各跑一次 ——
 * 所以本类构造时会打一条 WARN，提示"要真正防重复请提供 Redis"。
 *
 * @author jpfast
 */
@Slf4j
public class JvmJobLock implements JobLock {

    private final Map<String, Entry> holds = new ConcurrentHashMap<>();

    public JvmJobLock() {
        log.warn("【定时任务】未检测到 Redis，任务执行锁退化为**单 JVM** 锁："
                + "同一服务的多个副本仍会各执行一次（多实例部署请为服务配置 Redis）");
    }

    @Override
    public String tryLock(String key, long ttlMillis) {
        long now = System.currentTimeMillis();
        String token = Long.toHexString(now) + "-" + Math.abs(key.hashCode());
        Entry entry = holds.compute(key, (k, old) -> {
            if (old == null || old.expireAt <= now) {
                return new Entry(token, now + ttlMillis);
            }
            return old;
        });
        return token.equals(entry.token) ? token : null;
    }

    @Override
    public void unlock(String key, String token) {
        holds.computeIfPresent(key, (k, old) -> token.equals(old.token) ? null : old);
    }

    private record Entry(String token, long expireAt) {
    }
}
