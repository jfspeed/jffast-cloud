package io.github.jpfast.social.provider;

import io.github.jpfast.social.domain.SocialUser;

public interface SocialLoginProvider {

    String getProviderName();

    String getAuthorizationUrl(String state);

    String getAccessToken(String code);

    SocialUser getUserInfo(String accessToken);
}
