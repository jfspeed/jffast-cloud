package io.github.jpfast.common.security.util;

import cn.hutool.core.codec.Base64;
import cn.hutool.crypto.asymmetric.AsymmetricAlgorithm;
import cn.hutool.crypto.SecureUtil;

import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.List;

/**
 * RSA 密钥对生成工具
 * <p>
 * 运行方式：
 * <pre>
 * mvn compile -pl jpfast-common -q
 * java -cp "jpfast-common/target/classes;$(mvn -pl jpfast-common dependency:build-classpath -q -Dmdep.outputFile=-)" io.github.jpfast.common.security.util.RsaKeyGenerator
 * </pre>
 * 或在 IDE 中直接运行此类。
 */
public class RsaKeyGenerator {

    public static void main(String[] args) {
        List<String> keys = RSAUtil.generateKey();
        String publicKey = keys.get(0);
        String privateKey = keys.get(1);

        System.out.println("========== RSA 密钥对生成完成 ==========");
        System.out.println();
        System.out.println("【后端配置】将以下配置添加到环境变量或 application-dev.yml：");
        System.out.println();
        System.out.println("环境变量方式（推荐，写入 start-base.bat）：");
        System.out.println("set \"RSA_PRIVATE_KEY=" + privateKey + "\"");
        System.out.println("set \"RSA_PUBLIC_KEY=" + publicKey + "\"");
        System.out.println();
        System.out.println("或写入 application-dev.yml：");
        System.out.println("jpfast:");
        System.out.println("  rsa:");
        System.out.println("    private-key: " + privateKey);
        System.out.println("    public-key: " + publicKey);
        System.out.println();
        System.out.println("【前端配置】将公钥写入 jpfast-ui/.env.development：");
        System.out.println("VITE_RSA_PUBLIC_KEY = " + publicKey);
        System.out.println();
        System.out.println("=========================================");
    }
}
