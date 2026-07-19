package io.github.jpfast.common.security.util;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.springframework.stereotype.Component;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.crypto.asymmetric.AsymmetricAlgorithm;
import cn.hutool.crypto.asymmetric.KeyType;
import cn.hutool.crypto.asymmetric.RSA;
import io.github.jpfast.common.core.config.JpFastProperties;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class RSAUtil {

    private static JpFastProperties jpFastProperties;

    @Resource
    public void setJpFastProperties(JpFastProperties jpFastProperties) {
        RSAUtil.jpFastProperties = jpFastProperties;
    }

    public static HashMap<String, String> initKey(){
        RSA rsa_o = SecureUtil.rsa();
        String priKey = rsa_o.getPrivateKeyBase64();
        String  pubKey = rsa_o.getPublicKeyBase64();
        HashMap<String, String> map = new HashMap<>();
        map.put("priKey", priKey);
        map.put("pubKey", pubKey);
        return map;
    }

    public static String encryptByPublicKey(String content, String publicKeyStr) {
        RSA rsa = new RSA(null, publicKeyStr);
        byte[] contentBytes = content.getBytes(StandardCharsets.UTF_8);
        byte[] encryptBytes = rsa.encrypt(contentBytes, KeyType.PublicKey);
        return Base64.encode(encryptBytes);
    }

    public static String decryptByPrivateKey(String encryptContent, String privateKeyStr) {
        RSA rsa = new RSA(privateKeyStr, null);
        byte[] encryptBytes = Base64.decode(encryptContent);
        byte[] decryptBytes = rsa.decrypt(encryptBytes, KeyType.PrivateKey);
        return new String(decryptBytes, StandardCharsets.UTF_8);
    }

    public static String encryptByPrivateKey(String content, String privateKeyStr) {
        RSA rsa = new RSA(privateKeyStr, null);
        byte[] contentBytes = content.getBytes(StandardCharsets.UTF_8);
        byte[] encryptBytes = rsa.encrypt(contentBytes, KeyType.PrivateKey);
        return Base64.encode(encryptBytes);
    }

    public static String decryptByPublicKey(String encryptContent, String publicKeyStr) {
        RSA rsa = new RSA(null, publicKeyStr);
        byte[] encryptBytes = Base64.decode(encryptContent);
        byte[] decryptBytes = rsa.decrypt(encryptBytes, KeyType.PublicKey);
        return new String(decryptBytes, StandardCharsets.UTF_8);
    }

    public static String decryptPwd(String encryptPwd){
        if (jpFastProperties == null) {
            throw new IllegalStateException("RSAUtil 尚未完成初始化，请检查 jpfast.rsa 配置是否加载");
        }
        if (StrUtil.isEmpty(jpFastProperties.getPrivateKey())) {
            throw new RuntimeException("RSA私钥未配置，请检查环境变量 RSA_PRIVATE_KEY 或运行 RsaKeyGenerator 生成密钥对");
        }
        return decryptByPrivateKey(encryptPwd, jpFastProperties.getPrivateKey());
    }

    public static String encryptPwd(String pwd){
        return encryptByPublicKey(pwd, jpFastProperties.getPublicKey());
    }

    public static List<String> generateKey(){
        ArrayList<String> list = new ArrayList<>();
        KeyPair keyPair = SecureUtil.generateKeyPair(AsymmetricAlgorithm.RSA_ECB_PKCS1.getValue(), 2048);
        PublicKey publicKey = keyPair.getPublic();
        PrivateKey privateKey = keyPair.getPrivate();

        String publicKeyStr = Base64.encode(publicKey.getEncoded());
        String privateKeyStr = Base64.encode(privateKey.getEncoded());

        log.debug("公钥字符串：\n{}", publicKeyStr);
        log.debug("私钥字符串：\n{}", privateKeyStr);

        try {
            PublicKey restoredPubKey = SecureUtil.generatePublicKey(
                    AsymmetricAlgorithm.RSA_ECB_PKCS1.getValue(),
                    Base64.decode(publicKeyStr)
            );
            PrivateKey restoredPriKey = SecureUtil.generatePrivateKey(
                    AsymmetricAlgorithm.RSA_ECB_PKCS1.getValue(),
                    Base64.decode(privateKeyStr)
            );

            boolean pubKeyValid = Base64.encode(restoredPubKey.getEncoded()).equals(publicKeyStr);
            boolean priKeyValid = Base64.encode(restoredPriKey.getEncoded()).equals(privateKeyStr);

            log.debug("密钥恢复验证：公钥有效={}, 私钥有效={}", pubKeyValid, priKeyValid);
            list.add(publicKeyStr);
            list.add(privateKeyStr);
        } catch (Exception e) {
            log.error("密钥恢复失败：{}", e.getMessage(), e);
            throw new RuntimeException(e);
        }

        String plainText = "jd_supplier_123456";
        log.debug("原始明文：{}", plainText);

        String encryptResult = encryptByPublicKey(plainText, publicKeyStr);
        log.debug("公钥加密后（Base64）：{}", encryptResult);

        String decryptResult = decryptByPrivateKey(encryptResult, privateKeyStr);
        log.debug("私钥解密后：{}", decryptResult);

        String signResult = encryptByPrivateKey(plainText, privateKeyStr);
        log.debug("私钥加密（签名）后：{}", signResult);

        String verifyResult = decryptByPublicKey(signResult, publicKeyStr);
        log.debug("公钥解密（验签）后：{}", verifyResult);

        return list;
    }

    public static void main(String[] args) {
        log.info(RSAUtil.encryptByPublicKey("123456", "替换为公钥"));
        log.info("===========================================================================");
        generateKey();
    }
}
