package cn.jfspeed.oauth2.client.provider;


/**
 * GitHub 默认实现。接入地址走数据库配置；此处仅提供缺省 URL 模板兜底。
 *
 * @author jffast
 */
public class GithubOAuth2Provider extends AbstractOAuth2Provider {

    @Override
    public String getKey() {
        return "github";
    }

    @Override
    public String authorizeUrlTemplate() {
        return "https://github.com/login/oauth/authorize?client_id={client_id}&redirect_uri={redirect_uri}&scope={scope}&state={state}";
    }

    @Override
    public String tokenUrl() {
        return "https://github.com/login/oauth/access_token";
    }
}