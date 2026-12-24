package com.tomatolive.api;

import com.tomatolive.domain.Actor;
import com.tomatolive.domain.Order;
import com.tomatolive.domain.Role;
import com.tomatolive.repository.ActorRepository;
import com.tomatolive.repository.OrderRepository;
import com.tomatolive.service.TrackingService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
public class TrackingController {
    private final OrderRepository orderRepository;
    private final ActorRepository actorRepository;
    private final TrackingService trackingService;

    public TrackingController(OrderRepository orderRepository,
                              ActorRepository actorRepository,
                              TrackingService trackingService) {
        this.orderRepository = orderRepository;
        this.actorRepository = actorRepository;
        this.trackingService = trackingService;
    }

    @GetMapping("/api/orders/{id}/track")
    public SseEmitter track(@PathVariable String id, Authentication authentication) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        Actor actor = actorRepository.findById(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid actor"));
        if (actor.getRole() == Role.CUSTOMER && !order.getCustomerId().equals(actor.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot track this order");
        }
        if (actor.getRole() == Role.RESTAURANT && !order.getRestaurantId().equals(actor.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot track this order");
        }
        if (actor.getRole() == Role.RIDER
                && (order.getRiderId() == null || !order.getRiderId().equals(actor.getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot track this order");
        }

        SseEmitter emitter = trackingService.subscribe(id);
        try {
            emitter.send(SseEmitter.event().name("snapshot").data(Map.of(
                    "orderId", order.getId(),
                    "status", order.getStatus().name(),
                    "riderId", order.getRiderId() == null ? "" : order.getRiderId(),
                    "etaSeconds", order.getEtaSeconds() == null ? 0 : order.getEtaSeconds())));
        } catch (Exception exception) {
            emitter.completeWithError(exception);
        }
        return emitter;
    }
}
