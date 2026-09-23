package io.github.jpfast.job.handler;

import org.quartz.DisallowConcurrentExecution;

/**
 * 不并发执行的执行体 —— 对应 `sys_job.concurrent = 0`（交付默认）。
 *
 * <p><b>为什么需要单独一个类</b>：Quartz 的并发控制是 **Job 类级注解**
 * （{@link DisallowConcurrentExecution} 的语义按 `JobKey` 生效，跟"行"无关），
 * 所以"某条任务是否允许并发"只能通过**挑不同的 Job 类**来表达。
 * 改造前 `sys_job.concurrent` 字段一直是**死配置**（`QuartzManager` 只把它塞进 JobDataMap，没人读）。
 *
 * <p>行为说明：同类任务在前一次执行未结束时，本次触发会被 Quartz **排队等待**
 * （不是丢弃），跨副本的"同一时刻只跑一次"仍由 {@code JobLock}（Redis）负责。
 *
 * @author jpfast
 */
@DisallowConcurrentExecution
public class DisallowConcurrentQuartzJob extends DefaultQuartzJob {
}
