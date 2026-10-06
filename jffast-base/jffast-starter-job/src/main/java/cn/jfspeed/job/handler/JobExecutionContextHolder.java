package cn.jfspeed.job.handler;

import org.quartz.JobExecutionContext;

/**
 * @author jffast
 */
public class JobExecutionContextHolder {

    private static final ThreadLocal<JobExecutionContext> CONTEXT = new ThreadLocal<>();

    public static void set(JobExecutionContext context) {
        CONTEXT.set(context);
    }

    public static JobExecutionContext get() {
        return CONTEXT.get();
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
