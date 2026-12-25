package cn.jfspeed.system.service.config;

import java.util.List;
import java.util.Set;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import cn.hutool.core.util.StrUtil;
import cn.jfspeed.common.core.config.JfFastProperties;
import cn.jfspeed.common.security.util.RSAUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * RSA 密钥对缺失时的启动处理，与 Base 的 {@code cn.jfspeed.config.RsaKeyInitializer} 同口径。
 * <p>
 * 私钥一旦入库即永久泄露，而它的用途正是解密登录/改密请求中的密码明文，
 * 因此源码不内置任何默认密钥对，按环境分别处理：
 * <ul>
 *   <li><b>prod</b>：未显式注入 ⇒ 启动直接失败（fail-fast）。多实例部署时各实例密钥必须一致，
 *       否则登录请求打到不同实例会解密失败。</li>
 *   <li><b>dev / test</b>：未配置 ⇒ 生成一次性密钥对并打印 WARN，仅存在于当前进程内存。
 *       前端通过 {@code GET /sys/rsaPublicKey} 动态取公钥，无需手工同步。</li>
 * </ul>
 * 需要固定密钥时（多实例、灰度、prod），用 {@code cn.jfspeed.common.security.util.RsaKeyGenerator}
 * 生成后通过环境变量 {@code RSA_PRIVATE_KEY} / {@code RSA_PUBLIC_KEY} 成对注入。
 *
 * @author jffast
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RsaKeyInitializer implements ApplicationRunner {

    private final JfFastProperties rsaProperties;
    private final Environment environment;

    @Override
    public void run(ApplicationArguments args) {
        boolean privateKeyMissing = StrUtil.isBlank(rsaProperties.getPrivateKey());
        boolean publicKeyMissing = StrUtil.isBlank(rsaProperties.getPublicKey());
        if (!privateKeyMissing && !publicKeyMissing) {
            return;
        }

        if (isProduction()) {
            throw new IllegalStateException(
                    "生产环境必须显式配置 RSA 密钥对：请通过环境变量 RSA_PRIVATE_KEY / RSA_PUBLIC_KEY 注入"
                            + "（多实例部署时各实例必须一致，否则登录解密会失败）。"
                            + "缺失时登录/改密接口会 500，前端拿不到可用公钥，登录完全不可用。"
                            + "可用 cn.jfspeed.common.security.util.RsaKeyGenerator 生成。");
        }

        List<String> pair = RSAUtil.generateKey();
        rsaProperties.setPublicKey(pair.get(0));
        rsaProperties.setPrivateKey(pair.get(1));

        // 只提示「已自动生成」，绝不打印密钥内容：日志一旦被收集即等同于私钥泄露
        log.warn("================================================================");
        log.warn("未检测到 jffast.rsa 配置，已自动生成一次性密钥对（仅存在于当前进程内存，重启即失效）。");
        log.warn("当前为 {} 环境，可用于本地开发联调；前端经 GET /sys/rsaPublicKey 动态取公钥。",
                String.join(",", environment.getActiveProfiles()));
        log.warn("生产环境或多实例部署请成对注入 RSA_PRIVATE_KEY / RSA_PUBLIC_KEY，"
                + "否则各实例密钥不一致会导致登录解密失败。");
        log.warn("================================================================");
    }

    /** 非生产 profile 白名单：只有显式 dev / test 才放宽，其余（prod / staging / 未指定…）一律按生产严格。 */
    private static final Set<String> NON_PRODUCTION_PROFILES = Set.of("dev", "test");

    /**
     * 生产判定口径：除显式 dev / test 外一律按生产严格（空 profile 也算生产）。
     */
    static boolean isProductionProfile(String[] activeProfiles) {
        for (String profile : activeProfiles) {
            if (NON_PRODUCTION_PROFILES.contains(profile)) {
                return false;
            }
        }
        return true;
    }

    /** 是否为生产环境 */
    private boolean isProduction() {
        return isProductionProfile(environment.getActiveProfiles());
    }
}
