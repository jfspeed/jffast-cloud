package cn.jfspeed.cloud.common.config;

import cn.jfspeed.cloud.common.filter.SignedInternalCallDetector;
import cn.jfspeed.cloud.common.util.SignatureUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.context.refresh.ContextRefresher;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/**
 * 配置刷新端点：提供手动刷新配置的能力。
 * <p>
 * 使用方式：
 * <ul>
 *     <li>POST /config/refresh - 刷新配置并返回变更项</li>
 * </ul>
 * <p>
 * 注意：此端点默认<strong>不装配</strong>（fail-closed）。网关没有 {@code /api/config/**}
 * 路由，直连服务端口即可触达，裸奔即未授权刷新 + 变更项探查。只有运维明确在配置中声明
 * {@code jffast.cloud.config.refresh-enabled=true} 时才启用。
 *
 * <p><b>为何不用 {@code @SaCheckPermission}</b>：Cloud 各服务的 classpath 不含
 * {@code jffast-system}，Sa-Token 取不到会话 / 菜单权限列表，加 {@code @SaCheckPermission}
 * 会对所有人一律拒绝，端点形同不可用。因此改用与内部调用链一致的
 * 双重校验：
 * <ol>
 *   <li><b>已验签的内部调用</b>：{@code SignedInternalCallDetector#isTrustedInternalCall()}
 *       等价于 UserContextFilter 用共享密钥完成 HMAC 验签 + 时间戳 + nonce 防重放
 *       （底层即 {@code SignatureUtil}），并显式确认 {@code X-User-Id} / {@code X-User-Sign}
 *       签名头确实到达，证明调用方持有内部签名密钥，而非伪造请求头；</li>
 *   <li><b>绑定 loopback</b>：{@code HttpServletRequest#getRemoteAddr()} 必须是本机回环地址。
 *       即便签名密钥泄露，也只能在服务本机发起刷新，挡住经网关 / 网络直连服务端口的匿名调用。</li>
 * </ol>
 * 任一不满足即返回 403：既不能触发刷新，也拿不到返回的 {@code changedKeys} 配置项名集合。
 *
 * @author jffast
 */
@RestController
@RequestMapping("/config")
@ConditionalOnProperty(prefix = "jffast.cloud.config", name = "refresh-enabled",
        havingValue = "true", matchIfMissing = false)
public class ConfigRefreshController {

    private static final Logger log = LoggerFactory.getLogger(ConfigRefreshController.class);

    private final ContextRefresher contextRefresher;
    private final SignedInternalCallDetector internalCallDetector;

    public ConfigRefreshController(ContextRefresher contextRefresher,
                                   SignedInternalCallDetector internalCallDetector) {
        this.contextRefresher = contextRefresher;
        this.internalCallDetector = internalCallDetector;
    }

    /**
     * 手动刷新配置（仅允许「已验签内部调用 + loopback」）。
     *
     * @return 变更的配置项（未授权时返回 HTTP 403 空体）
     */
    @PostMapping("/refresh")
    public ResponseEntity<Set<String>> refresh(HttpServletRequest request) {
        boolean trustedInternal = internalCallDetector.isTrustedInternalCall();
        // 显式确认签名头确实到达（复用 SignatureUtil 的头部常量），防止 UserContext 被其它路径
        // 写入时把匿名请求误判为「已验签内部调用」。
        boolean signedHeadersPresent = !isBlank(request.getHeader(SignatureUtil.HEADER_USER_ID))
                && !isBlank(request.getHeader(SignatureUtil.HEADER_USER_SIGN));
        // 双重 fail-closed：既要是已验签的内部调用，TCP 对端又必须是 loopback。
        // 直接返回 403 而非抛异常：本栈 GlobalExceptionConfig 有 @ExceptionHandler(Exception.class)
        // 兜底（返回 500）与 BusinessException 兜底（返回 200），抛异常拿不到干净的 HTTP 403。
        // 直连服务端口的匿名请求两者皆不满足 ⇒ 403 空体，既不能刷新也拿不到 changedKeys。
        if (!trustedInternal || !signedHeadersPresent || !isLoopback(request)) {
            log.warn("[ConfigRefresh] 拒绝未授权刷新: remoteAddr={}, trustedInternal={}, signedHeaders={}",
                    request.getRemoteAddr(), trustedInternal, signedHeadersPresent);
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        log.info("[ConfigRefresh] 手动触发配置刷新");
        Set<String> changedKeys = contextRefresher.refresh();
        log.info("[ConfigRefresh] 配置刷新完成，变更项: {}", changedKeys);
        return ResponseEntity.ok(changedKeys);
    }

    private static boolean isLoopback(HttpServletRequest request) {
        String addr = request.getRemoteAddr();
        return "127.0.0.1".equals(addr) || "::1".equals(addr) || "0:0:0:0:0:0:0:1".equals(addr);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
