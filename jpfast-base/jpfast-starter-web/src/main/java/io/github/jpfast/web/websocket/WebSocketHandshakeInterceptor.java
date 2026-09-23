package io.github.jpfast.web.websocket;

import cn.dev33.satoken.stp.StpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * WebSocket 握手拦截器：认证方式按以下顺序尝试。
 * <ol>
 *   <li><b>握手子协议</b> {@code Sec-WebSocket-Protocol: jpfast-token.<urlencode(token)>}（推荐）——
 *       token **不出现在 URL** 里，不会被网关/代理的访问日志、浏览器历史记录留存；</li>
 *   <li><b>URL 参数</b> {@code ?token=xxx}（兼容旧前端 / 其它客户端）。</li>
 * </ol>
 *
 * <p>注意：服务端**不需要回选该子协议**（回选反而要求客户端已声明同名协议）；Spring 在
 * 未配置 supportedProtocols 时不会写响应头，浏览器允许"未协商子协议"的握手。
 *
 * @author jpfast
 */
@Slf4j
public class WebSocketHandshakeInterceptor implements HandshakeInterceptor {

    /** 子协议前缀（与前端 `shared/src/utils/websocket.ts` 的 TOKEN_SUBPROTOCOL 保持一致） */
    private static final String TOKEN_SUBPROTOCOL_PREFIX = "jpfast-token.";

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        try {
            if (request instanceof ServletServerHttpRequest servletRequest) {
                String token = resolveToken(servletRequest);
                if (token != null && !token.isEmpty()) {
                    Object loginId = StpUtil.getLoginIdByToken(token);
                    if (loginId != null) {
                        attributes.put("userId", Long.parseLong(loginId.toString()));
                        attributes.put("token", token);
                        log.debug("WebSocket 握手认证成功，userId: {}", loginId);
                        return true;
                    }
                }
            }
            log.warn("WebSocket 握手失败：未提供有效 token");
            return false;
        } catch (Exception e) {
            log.warn("WebSocket 握手认证失败", e);
            return false;
        }
    }

    /**
     * 取 token：优先握手子协议（`Sec-WebSocket-Protocol`），其次 URL 参数。
     *
     * <p>子协议形如 `jpfast-token.&lt;urlencode(token)&gt;` —— 前端做了 urlencode，因为子协议值里
     * 不允许出现逗号、空格等分隔符，而 Sa-Token 的 token 字符集不保证安全。
     */
    private String resolveToken(ServletServerHttpRequest request) {
        String header = request.getServletRequest().getHeader("Sec-WebSocket-Protocol");
        if (header != null && !header.isEmpty()) {
            for (String part : header.split(",")) {
                String candidate = part.trim();
                if (candidate.length() > TOKEN_SUBPROTOCOL_PREFIX.length()
                        && candidate.regionMatches(true, 0, TOKEN_SUBPROTOCOL_PREFIX, 0,
                                TOKEN_SUBPROTOCOL_PREFIX.length())) {
                    String raw = candidate.substring(TOKEN_SUBPROTOCOL_PREFIX.length());
                    return URLDecoder.decode(raw, StandardCharsets.UTF_8);
                }
            }
        }
        return request.getServletRequest().getParameter("token");
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // 握手完成后无需处理
    }
}
