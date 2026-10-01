package cn.jfspeed.flow.service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 工作流微服务启动类。
 * <p>
 * {@code scanBasePackages = "cn.jfspeed"} 是必要的：{@code jffast-flow} 的
 * 四个 Controller（流程分类/流程/任务/历史）与 Flowable 引擎自动配置都在该包下，
 * 只扫本包会漏掉它们。
 *
 * @author jffast
 */
@SpringBootApplication(scanBasePackages = "cn.jfspeed")
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "cn.jfspeed")
public class FlowServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(FlowServiceApplication.class, args);
    }
}
