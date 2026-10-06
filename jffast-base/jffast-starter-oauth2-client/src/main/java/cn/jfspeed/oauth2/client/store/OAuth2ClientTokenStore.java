package cn.jfspeed.oauth2.client.store;

import cn.jfspeed.oauth2.client.domain.OAuth2ClientToken;

/**
 * OAuth2 令牌存储抽象。默认实现复用系统内置 Redis（RedisUtil），
 * 业务方也可替换为自定义实现。
 *
 * @author jffast
 */
public interface OAuth2ClientTokenStore {

    OAuth2ClientToken get(String provider);

    void put(String provider, OAuth2ClientToken token);

    void evict(String provider);
}
