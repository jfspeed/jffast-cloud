package io.github.jpfast.web.websocket;

import org.springframework.web.socket.WebSocketSession;

/**
 * WebSocket 业务扩展点：由业务模块实现并以 Spring Bean 形式注册，
 * starter 的 {@link WebSocketService} 会在连接建立 / 断开 / 收到消息时回调。
 *
 * <p>所有方法均为默认空实现，业务方按需覆写即可；starter 不强制任何业务行为。</p>
 *
 * @author jpfast
 */
public interface WebSocketEventHandler {

    /**
     * 连接建立后回调。
     *
     * @param service starter 的 WebSocketService（可用于 sendToUser / sendToAll 等）
     * @param session 当前会话
     * @param userId  握手阶段解析出的用户 ID（未登录为 null）
     */
    default void onOpen(WebSocketService service, WebSocketSession session, Long userId) {
    }

    /**
     * 连接断开后回调。
     */
    default void onClose(WebSocketService service, WebSocketSession session, Long userId) {
    }

    /**
     * 收到文本消息后回调（心跳 ping 已由 starter 内部处理，不会转发到这里）。
     */
    default void onMessage(WebSocketService service, WebSocketSession session, Long userId, String payload) {
    }
}
