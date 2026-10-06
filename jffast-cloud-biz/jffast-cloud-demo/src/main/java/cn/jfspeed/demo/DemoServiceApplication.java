package cn.jfspeed.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * @author jffast
 */
@SpringBootApplication(scanBasePackages = "cn.jfspeed")
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "cn.jfspeed")
public class DemoServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DemoServiceApplication.class, args);
    }
}
