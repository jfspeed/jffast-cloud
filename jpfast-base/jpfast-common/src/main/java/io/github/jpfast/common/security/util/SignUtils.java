package io.github.jpfast.common.security.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.codec.digest.DigestUtils;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SignUtils {

    private static final long DEFAULT_TIMESTAMP_TIMEOUT = 5 * 60 * 1000L;

    public static Map<String, String> generateSign(Map<String, String> params, String secretKey) {
        if (params == null) {
            params = new HashMap<>();
        }
        if (secretKey == null || secretKey.trim().isEmpty()) {
            throw new IllegalArgumentException("签名密钥secretKey不能为空");
        }

        params.put("timestamp", String.valueOf(System.currentTimeMillis()));

        params.remove("sign");

        List<String> sortedKeys = new ArrayList<>(params.keySet());
        Collections.sort(sortedKeys);

        StringBuilder signStr = new StringBuilder();
        for (String key : sortedKeys) {
            String value = params.get(key);
            if (value != null && !value.trim().isEmpty()) {
                signStr.append(key).append(value);
            }
        }

        signStr.append(secretKey);
        String sign = DigestUtils.sha256Hex(signStr.toString());

        params.put("sign", sign);
        return params;
    }

    private static String generateSignVerify(Map<String, String> params, String secretKey) {
        if (params == null) {
            params = new HashMap<>();
        }
        if (secretKey == null || secretKey.trim().isEmpty()) {
            throw new IllegalArgumentException("签名密钥secretKey不能为空");
        }

        params.remove("sign");

        List<String> sortedKeys = new ArrayList<>(params.keySet());
        Collections.sort(sortedKeys);

        StringBuilder signStr = new StringBuilder();
        for (String key : sortedKeys) {
            String value = params.get(key);
            if (value != null && !value.trim().isEmpty()) {
                signStr.append(key).append(value);
            }
        }

        signStr.append(secretKey);
        String sign = DigestUtils.sha256Hex(signStr.toString());

        return sign;
    }

    public static boolean verifySign(Map<String, String> requestParams, String secretKey) {
        try {
            if (requestParams == null || secretKey == null || secretKey.trim().isEmpty()) {
                return false;
            }

            String requestSign = requestParams.remove("sign");
            if (requestSign == null || requestSign.trim().isEmpty()) {
                return false;
            }

            String timestampStr = requestParams.get("timestamp");
            if (timestampStr == null || timestampStr.trim().isEmpty()) {
                return false;
            }
            long timestamp = Long.parseLong(timestampStr);
            long now = System.currentTimeMillis();
            if (Math.abs(now - timestamp) > DEFAULT_TIMESTAMP_TIMEOUT) {
                return false;
            }

            Map<String, String> serverParams = new HashMap<>(requestParams);
            String serverSign = generateSignVerify(serverParams, secretKey);

            return requestSign.equalsIgnoreCase(serverSign);

        } catch (Exception e) {
            return false;
        }
    }

    public static void main(String[] args) {
        String secretKey = "my_private_secret_2026";
        Map<String, String> businessParams = new HashMap<>();
        businessParams.put("businessModule", "user_center");
        businessParams.put("userId", "1001");
        Map<String, String> requestParams = generateSign(businessParams, secretKey);
        log.info("调用方请求参数：{}", requestParams);

        boolean isValid = verifySign(requestParams, secretKey);
        log.info("签名校验结果：{}", isValid ? "合法" : "非法");

        requestParams.put("userId", "1002");
        boolean isInvalid = verifySign(requestParams, secretKey);
        log.info("篡改参数后校验结果：{}", isInvalid ? "合法" : "非法");
    }
}
