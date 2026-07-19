package io.github.jpfast.social.config;

import io.github.jpfast.social.mapper.SocialBindMapper;
import io.github.jpfast.social.provider.GiteeProvider;
import io.github.jpfast.social.provider.GithubProvider;
import io.github.jpfast.social.provider.MicrosoftProvider;
import io.github.jpfast.social.provider.SocialLoginProvider;
import io.github.jpfast.social.service.SocialLoginService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnClass(SocialLoginService.class)
@EnableConfigurationProperties(SocialProperties.class)
@ConditionalOnProperty(name = "jpfast.social.enabled", havingValue = "true")
public class JpFastSocialAutoConfiguration {

    @Bean("githubProvider")
    @ConditionalOnMissingBean(name = "githubProvider")
    @ConditionalOnProperty(name = "jpfast.social.providers.github.client-id")
    public GithubProvider githubProvider(SocialProperties props) {
        return new GithubProvider(props.getProviders().get("github"));
    }

    @Bean("giteeProvider")
    @ConditionalOnMissingBean(name = "giteeProvider")
    @ConditionalOnProperty(name = "jpfast.social.providers.gitee.client-id")
    public GiteeProvider giteeProvider(SocialProperties props) {
        return new GiteeProvider(props.getProviders().get("gitee"));
    }

    @Bean("microsoftProvider")
    @ConditionalOnMissingBean(name = "microsoftProvider")
    @ConditionalOnProperty(name = "jpfast.social.providers.microsoft.client-id")
    public MicrosoftProvider microsoftProvider(SocialProperties props) {
        return new MicrosoftProvider(props.getProviders().get("microsoft"));
    }

    @Bean
    @ConditionalOnMissingBean
    public SocialLoginService socialLoginService(SocialProperties socialProperties,
                                                 SocialBindMapper socialBindMapper,
                                                 ObjectProvider<SocialLoginProvider> providers) {
        return new SocialLoginService(socialProperties, socialBindMapper, providers.orderedStream().toList());
    }
}
