package cn.jfspeed.social.domain;

import cn.hutool.json.JSONUtil;
import lombok.Data;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * @author jffast
 */
@Data
public class SocialState {

    private String random;

    private String provider;

    private String targetUri;

    public String encode() {
        String json = JSONUtil.toJsonStr(this);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    public static SocialState decode(String encoded) {
        String json = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
        return JSONUtil.toBean(json, SocialState.class);
    }
}
