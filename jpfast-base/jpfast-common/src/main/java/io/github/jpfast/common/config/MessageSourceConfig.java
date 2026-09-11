package io.github.jpfast.common.config;

import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;

/**
 * 国际化配置
 *
 * <pre>
 * 使用方式：
 * 1. 在 Controller 中注入 MessageSource
 * 2. 使用 messageSource.getMessage("key", args, locale) 获取国际化文案
 * 3. 或使用 LocaleContextHolder.getLocale() 获取当前语言
 * </pre>
 *
 * @author jpfast
 */
@Configuration
public class MessageSourceConfig {

    @Bean
    public MessageSource messageSource() {
        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasename("classpath:messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setUseCodeAsDefaultMessage(true);
        return messageSource;
    }
}
