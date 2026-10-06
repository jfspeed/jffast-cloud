package cn.jfspeed.oauth2.client.provider;


/**
 * 通用兜底实现：authorize/token/redirect/scope 全部由数据库配置驱动，不做任何默认。
 * 对接任何标准 OAuth2 厂商时用 provider=generic + 数据库配置即可。
 *
 * @author jffast
 */
public class GenericOAuth2Provider extends AbstractOAuth2Provider {

    public static final String GENERIC = "generic";

    @Override
    public String getKey() {
        return GENERIC;
    }

    @Override
    public int getOrder() {
        return Integer.MAX_VALUE;
    }
}