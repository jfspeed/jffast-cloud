package cn.jfspeed.gateway.filter;

import cn.dev33.satoken.stp.StpUtil;
import cn.jfspeed.cloud.common.util.SignatureUtil;
import cn.jfspeed.gateway.handler.GatewayExceptionHandler;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.core.env.Environment;
import org.springframework.util.AntPathMatcher;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * 网关鉴权过滤器。
 * <p>
 * 职责：
 * <ul>
 *   <li>验证 Sa-Token 有效性（白名单路径跳过）</li>
 *   <li>将 X-User-Id 及对应 X-User-Sign（HmacSHA256 签名）注入请求 Header 传递给下游，供下游验签</li>
 *   <li>鉴权失败返回标准 JSON 错误响应</li>
 * </ul>
 * <p>
 * <b>白名单匹配的前提（改动前必读）</b>：比较对象是 {@code getRequestURI()}，即容器已完成
 * {@code ..}/{@code .} 段规范化、且默认拒绝编码斜杠（{@code %2F}）之后的原始路径。因此
 * {@code /api/sys/../api/sys/login} 这类变体到不了这里，而<b>匹配失败的后果是「要求鉴权」= fail-closed</b>。
 * 若将来换成 reactive 网关、或在前面再加一层会改写路径的代理，这个「原始 URI」前提就不成立，
 * 白名单必须重新审视（尤其 {@code /api/upload/**}、{@code /api/ws/**} 这类带通配的项）。
 *
 * @author jffast
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 100)
public class AuthGlobalFilter implements Filter {

    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_USER_SIGN = "X-User-Sign";

    /**
     * 任何环境都放行的白名单（登录、社交回调、上传文件）。
     * <p>
     * <b>必须是「未去前缀」的原始 URI</b>：本过滤器是 servlet Filter，在网关路由过滤器
     * （StripPrefix）之前执行，拿到的路径仍带 /api 前缀。历史配置写的是 /auth/login，
     * 与路由前缀对不上，导致 /api/... 的登录请求会被这里 401 拦掉。
     * <p>
     * 路径与 base 的 SysLoginController 对齐（去掉 /api 后落到 /sys/**）：
     * /sys/login、/sys/getCode（图形验证码）、/sys/needCaptcha、/sys/phoneLogin、/sys/sendPhoneCode。
     */
    private static final List<String> AUTH_EXCLUDE_COMMON = List.of(
            "/api/sys/login",
            "/api/sys/getCode",
            "/api/sys/needCaptcha",
            "/api/sys/phoneLogin",
            "/api/sys/sendPhoneCode",
            // 登录密码加密用的 RSA 公钥（公钥本身非机密），前端在**登录页就会拉取**、
            // 用来加密密码。不放行的后果是硬性断路：前端拿不到公钥即**阻止提交**
            // （不降级明文，见 shared/utils/rsa-key.js），登录按钮永远点不下去。
            // 与 base（jffast-boot 的 jffast.security.auth-excludes）及 cloud-system 服务侧
            // 白名单三项配套，缺任何一层这条链路都不通。
            "/api/sys/rsaPublicKey",
            // 只放行社交登录的「取授权链接」与「回调」两步——这两步必然发生在登录之前。
            // 不能写 /api/social/**：bind / unbind / binds 都要求已登录，
            // 整段放行会把它们也暴露给未认证请求（虽然后端 LoginUtil 仍会拦，但网关这一层不该轻易放开）。
            "/api/social/authorize",
            "/api/social/callback",
            // 上传文件（头像/附件）的静态资源。与 base 的 SaTokenConfig AUTH_WHITELIST 里的 /upload/** 对齐：
            // base 本就免登录可读，这里保持一致，否则登录页的头像、富文本内嵌图片会 401。
            // 若要收紧为「必须登录才能看上传文件」，删掉本项即可（前端需相应改为带 token 取图）。
            "/api/upload/**",
            // 站内通知 WebSocket 握手。**必须放行**：浏览器的 WebSocket API 无法自定义请求头，
            // 前端只能把 token 放在查询串（?token=xxx），而本过滤器是从 header 取 token 的，
            // 不放行则握手一律 401，表现为「实时铃铛永远不推送」。
            // 认证并未被绕过——由下游 WebSocketHandshakeInterceptor 用 Sa-Token 校验 ?token=，
            // 校验不过则握手失败。与 base 的 SaTokenConfig AUTH_WHITELIST 中 /ws/** 的处理一致。
            "/api/ws/**"
    );

    /**
     * 仅开发/测试环境放行的文档与监控端点，生产环境一律要求鉴权，避免信息暴露。
     * 注意：下面的 {@link #AUTH_EXCLUDE_HEALTH} 例外——存活探针任何环境都放行。
     */
    private static final List<String> AUTH_EXCLUDE_DEV_ONLY = List.of(
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/actuator/**"
    );

    /**
     * 任何环境都放行的存活探针。编排器（compose/k8s 健康检查）无法携带 token，
     * 探针固定打 GET /actuator/health；该端点默认只返回 UP/DOWN，无敏感信息。
     * 仅精确健康路径，其余 /actuator/** 仍按环境门控；Sentinel 侧同样由 shouldNotFilter 排除。
     */
    private static final List<String> AUTH_EXCLUDE_HEALTH = List.of(
            "/actuator/health",
            "/actuator/health/**"
    );

    private final String signSecret;
    private final Environment environment;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    /**
     * 额外白名单，配置项 {@code jffast.cloud.auth.extra-excludes}（逗号分隔，Ant 风格）。
     * <p>
     * <b>存在的意义</b>：让「放行哪些路径」变成配置而不是代码。需要放行新前缀时（例如接入商业能力后
     * 的 OAuth2 协议端点 {@code /api/oauth2/**}）只加一行配置即可——若靠改本类源码，每次框架升级都会
     * 产生 git 冲突，且私有改动容易在下一次同步时被覆盖。
     * <p>
     * 与另外两个白名单的区别：这里是**运营可配**的（任何环境都生效，包括生产），
     * 因为协议端点在生产同样必须匿名可达；写在这里的路径请自行确认安全边界。
     * <p>
     * 写法仍是「<b>未去前缀的原始 URI</b>」：本过滤器是 servlet Filter，在 StripPrefix 之前执行。
     */
    private final List<String> extraExcludes;

    public AuthGlobalFilter(@Value("${jffast.cloud.internal.sign-secret:}") String signSecret,
                            Environment environment) {
        if (signSecret == null || signSecret.isBlank()) {
            throw new IllegalStateException(
                    "jffast.cloud.internal.sign-secret 未配置：请通过环境变量 JFFAST_INTERNAL_SIGN_SECRET "
                            + "提供强随机密钥（例如 openssl rand -hex 32），拒绝以空密钥启动");
        }
        this.signSecret = signSecret;
        this.environment = environment;
        this.extraExcludes = Arrays.stream(environment.getProperty("jffast.cloud.auth.extra-excludes", "").split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
        // fail-fast：extra-excludes 在生产同样生效，一条 /** 等于无声关掉整网关鉴权，必须启动即炸
        for (String pattern : this.extraExcludes) {
            if ("**".equals(pattern) || "/**".equals(pattern)) {
                throw new IllegalStateException(
                        "jffast.cloud.auth.extra-excludes 不允许配置 [" + pattern + "]：该通配会放行所有请求（含生产），请改用精确前缀");
            }
        }
    }

    private boolean isExcluded(String path) {
        for (String excludePath : AUTH_EXCLUDE_COMMON) {
            if (pathMatcher.match(excludePath, path)) {
                return true;
            }
        }
        // 存活探针先行：任何环境都放行，避免编排器健康检查被 401 误判不健康
        for (String excludePath : AUTH_EXCLUDE_HEALTH) {
            if (pathMatcher.match(excludePath, path)) {
                return true;
            }
        }
        for (String excludePath : extraExcludes) {
            if (pathMatcher.match(excludePath, path)) {
                return true;
            }
        }
        if (!isProduction()) {
            for (String excludePath : AUTH_EXCLUDE_DEV_ONLY) {
                if (pathMatcher.match(excludePath, path)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 是否生产环境（fail-closed）：只有显式激活了开发类 profile（dev/test/local）
     * 才视为非生产；无 profile 或任何未知 profile（如 prod-cloud、online）一律按生产处理，
     * 避免 swagger/actuator 等 dev-only 白名单在生产误放行。
     */
    private static final Set<String> NON_PROD_PROFILES = Set.of("dev", "test", "local");

    private boolean isProduction() {
        String[] profiles = environment.getActiveProfiles();
        if (profiles.length == 0) {
            return true;
        }
        for (String profile : profiles) {
            if (!NON_PROD_PROFILES.contains(profile)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        String path = httpRequest.getRequestURI();

        if (isExcluded(path)) {
            chain.doFilter(request, response);
            return;
        }

        String token = httpRequest.getHeader("token");
        if (token == null || token.isEmpty()) {
            GatewayExceptionHandler.writeJsonResponse(httpResponse,
                    HttpStatus.UNAUTHORIZED.value(), "未登录或 Token 未传递");
            return;
        }

        // 校验 token 时抛异常 = **基础设施/配置问题**，不是「token 无效」：
        // Redis 连不上、Sa-Token DAO 配置不对、token-name 各服务不一致（key 前缀都对不上）等。
        // 这类情况必须与鉴权失败分开报，否则排查方向会被彻底带偏：
        // 2026-09-21 实测中，token-name 不一致被统一伪装成「Token 无效或已过期」，
        // 让人一直往「鉴权逻辑/token 过期」方向查，实际根因在配置。故此处：
        //   1) ERROR 级别打出异常与 URI（token 只记前缀，避免把凭据整串写进日志）；
        //   2) 对外返回 500 + 「系统繁忙，请稍后重试」，绝不沿用 401。
        Object loginId;
        try {
            loginId = StpUtil.getLoginIdByToken(token);
        } catch (Exception e) {
            log.error("Token 校验过程异常（非鉴权失败，请查 Redis 连通性 / sa-token 配置是否全服务一致）。uri={}, token={}",
                    httpRequest.getRequestURI(), maskToken(token), e);
            GatewayExceptionHandler.writeJsonResponse(httpResponse,
                    HttpStatus.INTERNAL_SERVER_ERROR.value(), "系统繁忙，请稍后重试");
            return;
        }

        if (loginId == null) {
            GatewayExceptionHandler.writeJsonResponse(httpResponse,
                    HttpStatus.UNAUTHORIZED.value(), "Token 无效或已过期");
            return;
        }

        String userId = loginId.toString();
        String sign = SignatureUtil.sign(signSecret, userId);
        chain.doFilter(new HeaderWrapper(httpRequest, Map.of(
                HEADER_USER_ID, userId,
                HEADER_USER_SIGN, sign
        )), response);
    }

    /**
     * 日志里只保留 token 前缀：token 是凭据，整串写进日志等于把可用登录态落到日志文件里。
     */
    private String maskToken(String token) {
        if (token == null) {
            return "null";
        }
        return token.length() <= 8 ? token.substring(0, 1) + "***" : token.substring(0, 8) + "***";
    }

    private static class HeaderWrapper extends HttpServletRequestWrapper {

        // 大小写不敏感：HTTP 头名本就不区分大小写。客户端若发小写 x-user-id，
        // 旧的精确匹配会漏掉覆盖，下游按大小写不敏感取值时就可能读到攻击者伪造的原值。
        private final Map<String, String> extraHeaders =
                new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        HeaderWrapper(HttpServletRequest request, Map<String, String> extraHeaders) {
            super(request);
            this.extraHeaders.putAll(extraHeaders);
        }

        @Override
        public String getHeader(String name) {
            if (extraHeaders.containsKey(name)) {
                return extraHeaders.get(name);
            }
            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (extraHeaders.containsKey(name)) {
                return Collections.enumeration(Collections.singletonList(extraHeaders.get(name)));
            }
            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            // 同样大小写不敏感：否则客户端的小写 x-user-id 与注入的大写 X-User-Id 会并存两条，
            // 下游按大小写不敏感取值时可能先命中攻击者那条
            Map<String, String> all = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            Enumeration<String> original = super.getHeaderNames();
            while (original.hasMoreElements()) {
                String name = original.nextElement();
                all.put(name, super.getHeader(name));
            }
            all.putAll(extraHeaders);
            return Collections.enumeration(all.keySet());
        }
    }
}
