package io.github.jpfast.common.security.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.util.DigestUtils;

import cn.hutool.core.date.DateUtil;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ApiParamSignUtil {

    public static final String apiParamSignKey = "sign";

    public static Map<String, String> generateAndAddApiSecret(String secretKey, Map<String, String> urlParams) {
        Map<String, String> newParams = new HashMap<>(urlParams);
        String secret = generateApiSecret(secretKey, urlParams);
        newParams.put(apiParamSignKey, secret);
        return newParams;
    }

    private static String generateApiSecret(String secretKey, Map<String, String> urlParams) {
        if (urlParams == null || urlParams.isEmpty()) {
            throw new IllegalArgumentException("参数缺失");
        }
        urlParams.remove(apiParamSignKey);
        TreeMap<String, String> sortedParams = new TreeMap<>(urlParams);
        StringBuilder paramStr = new StringBuilder();
        for (Map.Entry<String, String> entry : sortedParams.entrySet()) {
            paramStr.append(entry.getKey())
                    .append("=")
                    .append(entry.getValue())
                    .append("&");
        }
        paramStr.append("secretKey=").append(secretKey);
        return DigestUtils.md5DigestAsHex(paramStr.toString().getBytes(StandardCharsets.UTF_8));
    }

    public static String appendParamsToUrl(String baseUrl, Map<String, String> params) throws UnsupportedEncodingException {
        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            throw new IllegalArgumentException("基础URL不能为空");
        }
        if (params == null || params.isEmpty()) {
            return baseUrl;
        }
        StringBuilder urlBuilder = new StringBuilder(baseUrl);
        boolean hasExistingParams = baseUrl.contains("?");
        for (Map.Entry<String, String> entry : params.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (key == null || key.trim().isEmpty() || value == null) {
                continue;
            }
            String encodedKey = URLEncoder.encode(key, StandardCharsets.UTF_8.name());
            String encodedValue = URLEncoder.encode(value, StandardCharsets.UTF_8.name());
            if (hasExistingParams) {
                urlBuilder.append("&");
            } else {
                urlBuilder.append("?");
                hasExistingParams = true;
            }
            urlBuilder.append(encodedKey).append("=").append(encodedValue);
        }
        return urlBuilder.toString();
    }

    public static String sendPostWithJsonNode(String fullUrl, String jsonNode) throws IOException {
        URL url = new URL(fullUrl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded,application/json");
        try (OutputStream os = conn.getOutputStream()) {
            os.write(jsonNode.getBytes(StandardCharsets.UTF_8));
        }
        int responseCode = conn.getResponseCode();
        InputStream inputStream = (responseCode == 200)
                ? conn.getInputStream()
                : conn.getErrorStream();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) {
                response.append(line);
            }
            return response.toString();
        }
    }

    public static void main(String[] args) throws IOException {
        Date today = DateUtil.date();
        log.info("{}" ,DateUtil.beginOfDay(today));
        log.info("{}", DateUtil.endOfDay(today));

        String secretKey = "zFJGw4q35jENW46FC0jfJLTl6Ex5QKs4";
        Map<String, String> params = new HashMap<>();
        params.put("timestamp", String.valueOf(System.currentTimeMillis()));
        params.put("productCode", "112511B021");
        params.put("productVersion", "E1");
        params = generateAndAddApiSecret(secretKey, params);
        log.info("签名后的参数: {}", params);
        String fullUrl = appendParamsToUrl("https://jptool.cn/insurance-validation/rule/executeRule", params);
        log.info("拼接后的URL: {}", fullUrl);
    }
}
