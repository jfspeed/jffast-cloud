package io.github.jpfast.job.config;

import io.github.jpfast.job.manager.QuartzManager;
import io.github.jpfast.job.scanner.JobAnnotationScanner;
import io.github.jpfast.job.util.SpringContextHolder;
import org.quartz.Scheduler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnClass(Scheduler.class)
@EnableConfigurationProperties(JobProperties.class)
@ConditionalOnProperty(prefix = "jpfast.job", name = "enabled", havingValue = "true", matchIfMissing = true)
public class JpFastJobAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public SpringContextHolder springContextHolder() {
        return new SpringContextHolder();
    }

    @Bean
    @ConditionalOnMissingBean
    public QuartzManager quartzManager(Scheduler scheduler) {
        return new QuartzManager(scheduler);
    }

    @Bean
    @ConditionalOnMissingBean
    public JobAnnotationScanner jobAnnotationScanner() {
        return new JobAnnotationScanner();
    }
}
