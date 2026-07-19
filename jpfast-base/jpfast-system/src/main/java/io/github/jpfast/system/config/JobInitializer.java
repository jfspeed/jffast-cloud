package io.github.jpfast.system.config;

import io.github.jpfast.system.service.SysJobService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class JobInitializer implements CommandLineRunner {

    private final SysJobService sysJobService;

    @Override
    public void run(String... args) {
        try {
            sysJobService.init();
            log.info("定时任务初始化完成");
        } catch (Exception e) {
            log.error("定时任务初始化失败", e);
        }
    }
}
