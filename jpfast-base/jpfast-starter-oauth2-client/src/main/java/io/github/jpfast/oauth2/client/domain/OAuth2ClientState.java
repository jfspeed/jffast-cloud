package io.github.jpfast.oauth2.client.domain;

import cn.hutool.json.JSONUtil;
import lombok.Data;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * OAuth2 授权码模式 state（base64url JSON），用于回调与 token 换发时校验 provider 一致并防 CSRF。
 */
@Data
public class OAuth2ClientState {

    private String provider;
    private String nonce;
    private String redirectTo;

    public String encode() {
        String json = JSONUtil.toJsonStr(this);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    public static OAuth2ClientState decode(String encoded) {
        String json = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
        return JSONUtil.toBean(json, OAuth2ClientState.class);
    }
}
