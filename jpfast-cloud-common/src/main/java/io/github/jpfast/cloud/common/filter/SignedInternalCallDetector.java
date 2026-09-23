package io.github.jpfast.cloud.common.filter;

import io.github.jpfast.cloud.common.context.UserContext;
import io.github.jpfast.security.config.InternalCallDetector;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.stereotype.Component;

/**
 * 「已验签的内部调用」识别器（缺陷 #45 的云侧实现）。
 *
 * <h3>判定依据</h3>
 * {@link UserContext#getUserId()} <b>只有在</b> {@link UserContextFilter} 用共享密钥
 * （{@code jpfast.cloud.internal.sign-secret}）对 {@code X-User-Id} + {@code X-User-Sign}
 * <b>验签通过</b>后才会被写入 —— 所以"有值"等价于"调用方持有共享密钥"，即网关代理的请求或
 * 由服务经 Feign 透传（透传时签名原样复制，仍需再次验签）的请求。
 * 裸造一个 {@code X-User-Id} 是无效的（2026-09-23 跨服务探针实测：伪造 {@code X-User-Id: 999999}
 * 的写请求，落库 {@code createBy=1}）。
 *
 * <h3>为什么不透传用户 token</h3>
 * 备选方案是把用户的 {@code token} 也透传给下游（token relay），但那会让**用户凭据扩散到每个服务**，
 * 并且与"服务间用共享密钥签名互相认证"的既有设计相冲突。这里选择让下游识别"已验签的内部调用"，
 * 用户凭据不出服务边界。
 *
 * <h3>需要注意的能力边界</h3>
 * <ul>
 *   <li>内部调用期间<b>没有 Sa-Token 会话</b>：`LoginUtil` 那套（会话里的 {@code SysUser}、
 *       {@code getLoginUserId()} 等）拿不到用户；需要用户身份的内部调用请直接读
 *       {@link UserContext#getUserId()}。</li>
 *   <li>内部调用同样<b>不满足</b> {@code @SaCheckPermission}（权限列表来自会话/菜单，见缺陷 #36）——
 *       需要权限的内部接口应改为按其它方式授权，或由调用方在网关侧受限。</li>
 * </ul>
 *
 * @author jpfast
 */
@Component
@ConditionalOnClass(InternalCallDetector.class)
public class SignedInternalCallDetector implements InternalCallDetector {

    @Override
    public boolean isTrustedInternalCall() {
        return UserContext.getUserId() != null;
    }
}
