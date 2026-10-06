package cn.jfspeed.social.provider;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import cn.jfspeed.social.config.SocialProperties;
import cn.jfspeed.social.domain.SocialUser;
import cn.jfspeed.social.util.SocialHttpUtil;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * @author jffast
 */
public class GiteeProvider implements SocialLoginProvider {

    private static final String AUTH_URL = "https://gitee.com/oauth/authorize";
    private static final String TOKEN_URL = "https://gitee.com/oauth/token";
    private static final String USER_INFO_URL = "https://gitee.com/api/v5/user";

    private final SocialProperties.ProviderConfig config;

    public GiteeProvider(SocialProperties.ProviderConfig config) {
        this.config = config;
    }

    @Override
    public String getProviderName() {
        return "gitee";
    }

    @Override
    public String getAuthorizationUrl(String state) {
        String authUrl = config.getAuthorizationUrl() != null ? config.getAuthorizationUrl() : AUTH_URL;
        return authUrl
                + "?client_id=" + config.getClientId()
                + "&redirect_uri=" + URLEncoder.encode(config.getRedirectUri(), StandardCharsets.UTF_8)
                + "&response_type=code"
                + "&scope=" + (config.getScope() != null ? config.getScope() : "user_info emails")
                + "&state=" + state;
    }

    @Override
    public String getAccessToken(String code) {
        String tokenUrl = config.getTokenUrl() != null ? config.getTokenUrl() : TOKEN_URL;
        Map<String, String> params = new LinkedHashMap<>();
        params.put("grant_type", "authorization_code");
        params.put("client_id", config.getClientId());
        params.put("client_secret", config.getClientSecret());
        params.put("code", code);
        params.put("redirect_uri", config.getRedirectUri());

        String response = SocialHttpUtil.postForm(tokenUrl, params);
        JSONObject json = JSONUtil.parseObj(response);
        return json.getStr("access_token");
    }

    @Override
    public SocialUser getUserInfo(String accessToken) {
        String userInfoUrl = config.getUserInfoUrl() != null ? config.getUserInfoUrl() : USER_INFO_URL;
        String response = SocialHttpUtil.get(userInfoUrl + "?access_token=" + accessToken);
        JSONObject json = JSONUtil.parseObj(response);

        SocialUser user = new SocialUser();
        user.setProvider("gitee");
        user.setOpenId(json.getStr("id"));
        user.setUsername(json.getStr("login"));
        user.setNickname(json.getStr("name"));
        user.setAvatarUrl(json.getStr("avatar_url"));
        user.setEmail(json.getStr("email"));
        user.setRawUserInfo(response);
        return user;
    }
}
