package cn.jfspeed.common.security.util;


import cn.hutool.crypto.Mode;
import cn.hutool.crypto.Padding;
import cn.hutool.crypto.symmetric.AES;

import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;


/**
 * AES 加解密工具。
 * <p>
 * 注意：生产环境务必通过环境变量或 {@link #init(String, String)} 设置密钥，
 * 禁止在代码中硬编码密钥。
 * </p>
 *
 * @author jffast
 */
public class AESUtil {
    private static String encodeKey;
    private static String ivKey;

    static {
        encodeKey = System.getenv("JP_FAST_AES_KEY");
        ivKey = System.getenv("JP_FAST_AES_IV");
        if (encodeKey == null) {
            encodeKey = System.getProperty("jffast.aes.key");
        }
        if (ivKey == null) {
            ivKey = System.getProperty("jffast.aes.iv");
        }
    }

    public static void init(String key, String iv) {
        encodeKey = key;
        ivKey = iv;
    }

    private static void ensureInitialized() {
        if (encodeKey == null || ivKey == null) {
            throw new IllegalStateException("AES 密钥未配置，请先调用 AESUtil.init(key, iv) 或设置环境变量 JP_FAST_AES_KEY / JP_FAST_AES_IV");
        }
    }

    public static String encryptFromString(String data, Mode mode, Padding padding) {
        ensureInitialized();
        AES aes;
        if (Mode.CBC == mode) {
            aes = new AES(mode, padding,
                    new SecretKeySpec(encodeKey.getBytes(StandardCharsets.UTF_8), "AES"),
                    new IvParameterSpec(ivKey.getBytes(StandardCharsets.UTF_8)));
        } else {
            aes = new AES(mode, padding,
                    new SecretKeySpec(encodeKey.getBytes(StandardCharsets.UTF_8), "AES"));
        }
        return aes.encryptBase64(data, StandardCharsets.UTF_8);
    }

    public static String decryptFromString(String data, Mode mode, Padding padding) {
        ensureInitialized();
        AES aes;
        if (Mode.CBC == mode) {
            aes = new AES(mode, padding,
                    new SecretKeySpec(encodeKey.getBytes(StandardCharsets.UTF_8), "AES"),
                    new IvParameterSpec(ivKey.getBytes(StandardCharsets.UTF_8)));
        } else {
            aes = new AES(mode, padding,
                    new SecretKeySpec(encodeKey.getBytes(StandardCharsets.UTF_8), "AES"));
        }
        byte[] decryptDataBase64 = aes.decrypt(data);
        return new String(decryptDataBase64, StandardCharsets.UTF_8);
    }

}
