package com.asyncmsg.sse;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * SseEmitterRegistry - Manages active SSE connections per recipient.
 *
 * Objective 7: Provide mechanisms for clients to receive asynchronous
 * responses via Server-Sent Events (SSE).
 *
 * Each recipient can have multiple browser tabs / connections.
 * ConcurrentHashMap + CopyOnWriteArrayList ensure thread safety.
 */
@Component
public class SseEmitterRegistry {

    // recipient -> list of active SSE emitters (one per open browser tab)
    private final Map<String, List<SseEmitter>> registry = new ConcurrentHashMap<>();

    /**
     * Register a new SSE emitter for a recipient.
     * Timeout = 5 minutes; cleans itself up on complete/timeout/error.
     */
    public SseEmitter register(String recipient) {
        SseEmitter emitter = new SseEmitter(5 * 60 * 1000L); // 5 minutes

        registry.computeIfAbsent(recipient, k -> new CopyOnWriteArrayList<>()).add(emitter);

        Runnable cleanup = () -> removeEmitter(recipient, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(e -> cleanup.run());

        System.out.println("[SSE] New emitter registered for: " + recipient
                + " | Total emitters: " + registry.get(recipient).size());
        return emitter;
    }

    /**
     * Push an event to ALL active SSE connections for a given recipient.
     */
    public void pushToRecipient(String recipient, Object data) {
        List<SseEmitter> emitters = registry.getOrDefault(recipient, List.of());
        List<SseEmitter> deadEmitters = new CopyOnWriteArrayList<>();

        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name("message-delivered")
                        .data(data));
                System.out.println("[SSE] Event pushed to: " + recipient);
            } catch (IOException e) {
                deadEmitters.add(emitter);
                System.out.println("[SSE] Dead emitter removed for: " + recipient);
            }
        }
        emitters.removeAll(deadEmitters);
    }

    /**
     * Broadcast an event to ALL connected clients.
     */
    public void broadcastAll(Object data) {
        registry.forEach((recipient, emitters) -> pushToRecipient(recipient, data));
    }

    private void removeEmitter(String recipient, SseEmitter emitter) {
        List<SseEmitter> emitters = registry.get(recipient);
        if (emitters != null) {
            emitters.remove(emitter);
            if (emitters.isEmpty()) registry.remove(recipient);
        }
    }

    public int getTotalConnections() {
        return registry.values().stream().mapToInt(List::size).sum();
    }
}
