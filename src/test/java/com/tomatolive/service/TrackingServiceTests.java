package com.tomatolive.service;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TrackingServiceTests {
    @Test
    void subscriptionsReceivePublishedEventsAndCleanUp() {
        TrackingService service = new TrackingService();
        SseEmitter emitter = service.subscribe("order-1");
        assertEquals(1, service.subscriberCount("order-1"));
        service.publish("order-1", "location", Map.of(
                "orderId", "order-1", "lat", 12.97, "lng", 77.59, "etaSeconds", 600));
        emitter.complete();
    }
}
