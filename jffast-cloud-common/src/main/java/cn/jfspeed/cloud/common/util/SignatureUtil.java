package cn.jfspeed.cloud.common.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/**
 * 网关与下游微服务之间的内部签名工具。
 * <p>
 * 网关发放可信用户身份头 {@code X-User-Id} 与对应的 {@code X-User-Sign}（HmacSHA256 摘要），
 * 下游 {@code UserContextFilter} 使用共享密钥验签通过后才采信 {@code X-User-Id}，
 * 从而避免非法请求绕过网关直连微服务端口时伪造用户身份。
 * <p>
 * 纯静态工具，不依赖 Spring，密钥由各端配置注入。
 *
 * @author jffast
 */
public final class SignatureUtil {

    /** 可信用户 ID 头。 */
    public static final String HEADER_USER_ID = "X-User-Id";
    /** 签名头。 */
    public static final String HEADER_USER_SIGN = "X-User-Sign";
    /** 签名时间戳（epoch 秒），用于限制重放窗口。 */
    public static final String HEADER_USER_TIMESTAMP = "X-User-Timestamp";
    /** 一次性随机数，同一个 nonce 只允许成功验签一次。 */
    public static final String HEADER_USER_NONCE = "X-User-Nonce";

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private SignatureUtil() {
    }

    /**
     * 构造签名负载：{@code userId + '\n' + timestamp + '\n' + nonce}。
     *
     * <p>换行分隔可以避免「userId=12, timestamp=3」与「userId=1, timestamp=23」这类拼接歧义。
     * 时间戳与 nonce 让签名随请求一次性变化，抓包重放会被下游时间窗口与 nonce 消费拒绝。
     */
    public static String payload(String userId, String timestamp, String nonce) {
        return userId + '\n' + timestamp + '\n' + nonce;
    }

    /**
     * 计算请求负载的 HmacSHA256 签名（十六进制小写）。
     */
    public static String sign(String secret, String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            return bytesToHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("HmacSHA256 算法不可用：" + e.getMessage(), e);
        }
    }

    /**
     * 常量时间比较，校验签名是否匹配。
     * <p>
     * secret / payload / signature 任一为空时视为验签失败，不抛异常，由调用方按匿名处理。
     */
    public static boolean verify(String secret, String payload, String signature) {
        if (isEmpty(secret) || isEmpty(payload) || isEmpty(signature)) {
            return false;
        }
        String expected = sign(secret, payload);
        byte[] a = expected.getBytes(StandardCharsets.UTF_8);
        byte[] b = signature.getBytes(StandardCharsets.UTF_8);
        if (a.length != b.length) {
            return false;
        }
        return MessageDigest.isEqual(a, b);
    }

    private static boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder hex = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            hex.append(String.format(Locale.ROOT, "%02x", b));
        }
        return hex.toString();
    }
}