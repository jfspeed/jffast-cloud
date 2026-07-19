package io.github.jpfast.common.security.util;

import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.crypto.digest.DigestUtil;
import io.github.jpfast.common.core.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.DigestUtils;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
@Slf4j
public class EncryptionUtil {
    public static final String PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA1";
    public static final int SALT_BYTE_SIZE = 16;
    public static final int HASH_BIT_SIZE = 64;
    public static final int PBKDF2_ITERATIONS = 1000;
    public static final String apiParamSignKey = "sign";
    public static final String apiParamTimeKey = "timestamp";

    private EncryptionUtil() {
    }

    public static String getEncryptPassowrd(String rawPassword) {
        String sha256Pwd = DigestUtil.sha256Hex(rawPassword);
        String newPassword = BCrypt.hashpw(sha256Pwd);
        return newPassword;
    }

    public static boolean verifyPassword(String inputPassword,String dbPassword) {
        String inputSha256Pwd = DigestUtil.sha256Hex(inputPassword);
        return BCrypt.checkpw(inputSha256Pwd, dbPassword);
    }

    public static String generateRandom(int length, boolean isNumber) {
        String str = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        if (isNumber) {
            str = "0123456789";
        }

        Random random = new Random();
        StringBuffer sb = new StringBuffer();

        for(int i = 0; i < length; ++i) {
            int number = random.nextInt(str.length());
            sb.append(str.charAt(number));
        }

        return sb.toString();
    }

    public static Map<String, String> generateAndAddApiSecret(String secretKey, Map<String, String> urlParams) {
        Map<String, String> newParams = new HashMap<>(urlParams);
        String secret = generateApiSecret(secretKey,urlParams);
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

        log.info("生成的参数：{}",paramStr.toString());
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

            String encodedKey =  URLEncoder.encode(key, StandardCharsets.UTF_8.name());
            String encodedValue =  URLEncoder.encode(value, StandardCharsets.UTF_8.name());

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

    public static void verifyFromApiParams(String secretKey,Map<String, String> urlParams) {
        String receivedSecret = urlParams.get(apiParamSignKey);
        if (receivedSecret == null || receivedSecret.trim().isEmpty()) {
            throw new BusinessException("签名参数缺失");
        }

        try {
            String expectedSecret = generateApiSecret(secretKey,urlParams);

            boolean isEqual = expectedSecret.equalsIgnoreCase(receivedSecret.trim());
            if (!expectedSecret.equalsIgnoreCase(receivedSecret.trim())) {
                log.error("签名验证不通过，预期：{}，实际：{}", expectedSecret, receivedSecret);
                throw new BusinessException("签名验证不通过");
            }
        } catch (IllegalArgumentException e) {
            throw new BusinessException("参数不完整时验证失败");
        }
    }

    public static void verifyFromApiParamsWithTimeout(String secretKey,
                                                      Map<String, String> urlParams,
                                                      long timeoutMillis) {
        verifyFromApiParams(secretKey,urlParams);

        try {
            String timestampStr = urlParams.get(apiParamTimeKey);
            long requestTime = Long.parseLong(timestampStr);
            long currentTime = System.currentTimeMillis();

             if( Math.abs(currentTime - requestTime) > timeoutMillis){
                 throw new BusinessException("签名已过期");
             }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("时间戳参数不正确");
        }
    }

    public static void main(String[] args) {
        String secretKey = "123456";
        Map<String, String> params = new HashMap<>();
        params.put(apiParamTimeKey, String.valueOf(System.currentTimeMillis()));
        params.put("productCode", "kk9988");
        params.put("productVersion", "E1");
        params = generateAndAddApiSecret(secretKey,params);
        log.info("签名参数：{}", params);
        verifyFromApiParams(secretKey, params);

        log.info("验证通过");
        boolean aaa = verifyPassword("A@123456", "$2a$10$kdTFDHVHC1BqF27jIW2rCOz2ynb5ZrxwzZGaOqbexKi5ofOHgmvNK");
        log.info("密码验证结果：{}", aaa);
    }
}
