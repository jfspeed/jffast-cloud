package io.github.jpfast.common.web.util;

import io.github.jpfast.common.security.util.RSAUtil;
import io.github.jpfast.common.security.util.SignUtils;
import cn.hutool.json.JSONUtil;
import io.github.jpfast.common.web.domain.dto.ApiPointParam;
import io.github.jpfast.common.core.exception.BusinessException;

import java.util.HashMap;
import java.util.Map;

public class ApiUtil {

    public static Map<String, String> getRequestMap(ApiPointParam paramDTO, String rsaPrivateKey, String appSecret) {
        String data = paramDTO.getData();
        String dataStr;
        try {
            dataStr = RSAUtil.decryptByPrivateKey(data, rsaPrivateKey);
        } catch (Exception e) {
            throw new BusinessException(ApiErrorCode.RSA_DECRYPT_FAILED);
        }

        Map<String, String> tempMap = JSONUtil.toBean(dataStr, Map.class);
        boolean flag = SignUtils.verifySign(tempMap, appSecret);
        if (!flag) {
            throw new BusinessException(ApiErrorCode.SIGN_VERIFY_FAILED);
        }
        return tempMap;
    }

    public static Map<String, Object> getResponseMap(Map<String, String> paramMap, String appSecret, String publicKeyStr) {
        Map<String, String> signMap = SignUtils.generateSign(paramMap, appSecret);
        Map<String, Object> paramMapLast = new HashMap<>();
        String dataStr = RSAUtil.encryptByPublicKey(JSONUtil.toJsonStr(signMap), publicKeyStr);
        paramMapLast.put("data", dataStr);
        return paramMapLast;
    }

    public static Map<String, String> getDataMap(String encryptDataStr, String privateKeyStr) {
        String dataStr = RSAUtil.decryptByPrivateKey(encryptDataStr, privateKeyStr);
        return JSONUtil.toBean(dataStr, Map.class);
    }
}
