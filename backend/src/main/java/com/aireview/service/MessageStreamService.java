package com.aireview.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * SSE 推送注册表：把事件实时推送给指定用户的所有在线连接。
 *
 * <p>客户端用 fetch 带 Authorization 头订阅 {@code GET /api/messages/stream}，收到
 * 事件后自行解析 JSON。事件格式见 {@link com.aireview.dto.MessageEvent}。
 */
@Service
public class MessageStreamService {
    private static final long TIMEOUT_MS = 6L * 60 * 60 * 1000;

    private final Map<Long, Set<SseEmitter>> emitters = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    public MessageStreamService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public SseEmitter subscribe(Long userId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        emitters.computeIfAbsent(userId, key -> ConcurrentHashMap.newKeySet()).add(emitter);
        emitter.onCompletion(() -> unsubscribe(userId, emitter));
        emitter.onTimeout(() -> unsubscribe(userId, emitter));
        emitter.onError(error -> unsubscribe(userId, emitter));
        return emitter;
    }

    public void publishToUser(Long userId, Object event) {
        Set<SseEmitter> set = emitters.get(userId);
        if (set == null || set.isEmpty()) {
            return;
        }
        String json;
        try {
            json = objectMapper.writeValueAsString(event);
        } catch (Exception exception) {
            return;
        }
        for (SseEmitter emitter : new ArrayList<>(set)) {
            try {
                emitter.send(SseEmitter.event().name("message").data(json));
            } catch (Exception exception) {
                unsubscribe(userId, emitter);
            }
        }
    }

    private void unsubscribe(Long userId, SseEmitter emitter) {
        Set<SseEmitter> set = emitters.get(userId);
        if (set == null) {
            return;
        }
        set.remove(emitter);
        if (set.isEmpty()) {
            emitters.remove(userId);
        }
    }
}
