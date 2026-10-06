package cn.jfspeed.oauth2.client.provider;


/**
 * Gitee 默认实现。
 *
 * @author jffast
 */
public class GiteeOAuth2Provider extends AbstractOAuth2Provider {

    @Override
    public String getKey() {
        return "gitee";
    }

    @Override
    public String authorizeUrlTemplate() {
        return "https://gitee.com/oauth/authorize?client_id={client_id}&redirect_uri={redirect_uri}&scope={scope}&state={state}";
    }

    @Override
    public String tokenUrl() {
        return "https://gitee.com/oauth/token";
    }
}