package cn.jfspeed.system.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import cn.jfspeed.file.config.FileStorageProperties;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

/**
 * 异步任务执行器：固定小线程池执行导入导出任务，队列满时由调用线程兜底执行
 *
 * @author jffast
 */
@Component
public class SysTaskRunner {

    private final ThreadPoolExecutor executor;

    private final FileStorageProperties fileStorageProperties;

    public SysTaskRunner(FileStorageProperties fileStorageProperties) {
        this.fileStorageProperties = fileStorageProperties;
        AtomicInteger threadIndex = new AtomicInteger(1);
        this.executor = new ThreadPoolExecutor(2, 2, 60, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(100),
                runnable -> {
                    Thread thread = new Thread(runnable);
                    thread.setName("sys-task-" + threadIndex.getAndIncrement());
                    return thread;
                },
                new ThreadPoolExecutor.CallerRunsPolicy());
    }

    /**
     * 提交任务
     */
    public void submit(Runnable task) {
        executor.execute(task);
    }

    /**
     * 任务文件落盘目录（本地存储目录下 task 子目录），不存在则创建
     */
    public Path taskDir() throws IOException {
        Path dir = Paths.get(fileStorageProperties.getLocal().getPath(), "task");
        Files.createDirectories(dir);
        return dir;
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdown();
    }
}
