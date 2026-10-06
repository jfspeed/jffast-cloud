package cn.jfspeed.oauth2.client.provider;


/**
 * Microsoft（Azure AD / Entra ID）默认实现。
 *
 * @author jffast
 */
public class MicrosoftOAuth2Provider extends AbstractOAuth2Provider {

    @Override
    public String getKey() {
        return "microsoft";
    }

    @Override
    public String tokenUrl() {
        return "https://login.microsoftonline.com/common/oauth2/v2.0/token";
    }
}