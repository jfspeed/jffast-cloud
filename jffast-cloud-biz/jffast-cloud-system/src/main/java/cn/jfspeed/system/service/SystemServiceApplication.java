package cn.jfspeed.system.service;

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
public class SystemServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SystemServiceApplication.class, args);
    }
}
