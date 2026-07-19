package io.github.jpfast.web.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Knife4jConfig {

    @Value("${app.name:jpfast}")
    private String appName;

    @Bean
    public OpenAPI springShopOpenAPI() {
        return new OpenAPI()
                .info(new Info().title(appName)
                        .description(appName + " API文档")
                        .version("v1.0")
                        .contact(new Contact().name("admin").url("https://jptool.cn")))
                .externalDocs(new ExternalDocumentation()
                        .description(appName + " 补充文档")
                        .url("https://jptool.cn"));
    }

}
