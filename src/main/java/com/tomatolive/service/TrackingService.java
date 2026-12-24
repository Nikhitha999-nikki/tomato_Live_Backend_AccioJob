package com.tomatolive.service;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class TrackingService {
    private final Map<String, CopyOnWriteArrayList<SseEmitter>> subscribers =
            new ConcurrentHashMap<>();

    public SseEmitter subscribe(String orderId) {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        CopyOnWriteArrayList<SseEmitter> list =
                subscribers.computeIfAbsent(orderId, key -> new CopyOnWriteArrayList<>());
        list.add(emitter);
        emitter.onCompletion(() -> remove(orderId, emitter));
        emitter.onTimeout(() -> remove(orderId, emitter));
        emitter.onError(error -> remove(orderId, emitter));
        return emitter;
    }

    public void publish(String orderId, String eventName, Map<String, Object> data) {
        for (SseEmitter emitter : subscribers.getOrDefault(orderId, new CopyOnWriteArrayList<>())) {
            try {
                emitter.send(SseEmitter.event().name(eventName).data(data));
            } catch (IOException | IllegalStateException exception) {
                remove(orderId, emitter);
            }
        }
    }

    public int subscriberCount(String orderId) {
        return subscribers.getOrDefault(orderId, new CopyOnWriteArrayList<>()).size();
    }

    private void remove(String orderId, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> list = subscribers.get(orderId);
        if (list != null) {
            list.remove(emitter);
            if (list.isEmpty()) subscribers.remove(orderId, list);
        }
    }
}
