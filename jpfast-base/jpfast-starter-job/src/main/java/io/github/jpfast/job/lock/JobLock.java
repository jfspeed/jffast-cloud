package io.github.jpfast.job.lock;

/**
 * 任务执行的分布式锁 —— 保证**同一个任务在任意时刻只有一个实例在执行**。
 *
 * <p>为什么需要它：cloud 各服务用 Quartz 默认的**内存** RAMJobStore（非集群），
 * 同一服务的多个副本都会各自调度同一个任务；base 单体的 JDBC jobstore 也是
 * `isClustered=false`（缺陷 #41/#48）⇒ 没有锁就会"每个副本跑一次"。
 *
 * @author jpfast
 */
public interface JobLock {

    /**
     * 尝试获取锁（不等待）。
     *
     * @param key       锁 key
     * @param ttlMillis 锁的存活时间（毫秒），只用于兜底"实例崩溃/断电后锁没释放"
     * @return 获取成功返回 **持有凭证**（释放时必须带上，防误删别人的锁）；失败返回 {@code null}
     */
    String tryLock(String key, long ttlMillis);

    /**
     * 释放锁（只释放自己持有的：凭证不匹配则不动）。
     *
     * @param key   锁 key
     * @param token {@link #tryLock} 返回的持有凭证
     */
    void unlock(String key, String token);
}
