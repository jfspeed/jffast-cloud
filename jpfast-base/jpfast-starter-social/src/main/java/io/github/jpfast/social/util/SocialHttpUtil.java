package io.github.jpfast.social.util;

import io.github.jpfast.common.core.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.client.WebClient;

import java.net.URI;
import java.util.Map;

@Slf4j
public class SocialHttpUtil {

    private static final WebClient WEB_CLIENT = WebClient.builder().build();

    public static String get(String url) {
        try {
            return WEB_CLIENT.get()
                    .uri(URI.create(url))
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
        } catch (Exception e) {
            throw new BusinessException(400, "HTTP GET 请求失败: " + e.getMessage());
        }
    }

    public static String getWithAuth(String url, String accessToken) {
        try {
            return WEB_CLIENT.get()
                    .uri(URI.create(url))
                    .header("Authorization", "Bearer " + accessToken)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
        } catch (Exception e) {
            throw new BusinessException(400, "HTTP GET 请求失败: " + e.getMessage());
        }
    }

    public static String postForm(String url, Map<String, String> params) {
        try {
            MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
            params.forEach(formData::add);
            return WEB_CLIENT.post()
                    .uri(URI.create(url))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .bodyValue(formData)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
        } catch (Exception e) {
            throw new BusinessException(400, "HTTP POST 请求失败: " + e.getMessage());
        }
    }
}
