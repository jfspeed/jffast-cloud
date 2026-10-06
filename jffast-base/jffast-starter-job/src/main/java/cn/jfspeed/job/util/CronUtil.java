package cn.jfspeed.job.util;

import org.quartz.CronExpression;

import java.text.ParseException;
import java.util.Date;

/**
 * @author jffast
 */
public class CronUtil {

    public static boolean isValid(String cronExpression) {
        try {
            new CronExpression(cronExpression);
            return true;
        } catch (ParseException e) {
            return false;
        }
    }

    public static void validate(String cronExpression) {
        if (!isValid(cronExpression)) {
            throw new IllegalArgumentException("CRON表达式不合法: " + cronExpression);
        }
    }

    public static Date getNextExecution(String cronExpression) {
        try {
            CronExpression cron = new CronExpression(cronExpression);
            return cron.getNextValidTimeAfter(new Date());
        } catch (ParseException e) {
            return null;
        }
    }
}
