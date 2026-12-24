package com.tomatolive.service;

import com.tomatolive.domain.Actor;
import com.tomatolive.domain.Order;
import com.tomatolive.domain.OrderStatus;
import com.tomatolive.domain.Role;
import com.tomatolive.repository.ActorRepository;
import com.tomatolive.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class SupportService {
    private final OrderRepository orderRepository;
    private final ActorRepository actorRepository;
    private final RiderLocationService riderLocationService;
    private final GeminiSupportFormatter geminiFormatter;

    public SupportService(OrderRepository orderRepository,
                          ActorRepository actorRepository,
                          RiderLocationService riderLocationService,
                          GeminiSupportFormatter geminiFormatter) {
        this.orderRepository = orderRepository;
        this.actorRepository = actorRepository;
        this.riderLocationService = riderLocationService;
        this.geminiFormatter = geminiFormatter;
    }

    public Map<String, Object> ask(String actorId, String question, String orderId) {
        Actor actor = actorRepository.findById(actorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid actor"));
        Order order = getOrderForTool(actor, orderId);

        String lower = question.toLowerCase();
        if (lower.contains("late") || lower.contains("delay")) {
            String reason = classifyDelayReason(order);
            String answer = "Order " + order.getId() + " is " + order.getStatus().name()
                    + ". Delay reason: " + reason + ".";
            return Map.of(
                    "answer", geminiFormatter.format(answer),
                    "toolsUsed", List.of("getOrderStatus", "getOrderTimeline", "getDelayReason"),
                    "orderId", order.getId(),
                    "status", order.getStatus().name());
        }
        if (lower.contains("where") || lower.contains("location") || lower.contains("track")) {
            String riderInfo = getRiderLocation(order);
            String eta = order.getEtaSeconds() == null
                    ? "ETA is not available yet."
                    : "ETA is " + order.getEtaSeconds() + " seconds.";
            String answer = "Order " + order.getId() + " is " + order.getStatus().name()
                    + ". " + riderInfo + " " + eta;
            return Map.of(
                    "answer", geminiFormatter.format(answer),
                    "toolsUsed", List.of("getOrderStatus", "getRiderLocation"),
                    "orderId", order.getId(),
                    "status", order.getStatus().name());
        }
        String answer = "Order " + order.getId() + " is currently " + order.getStatus().name() + ".";
        return Map.of(
                "answer", geminiFormatter.format(answer),
                "toolsUsed", List.of("getOrderStatus"),
                "orderId", order.getId(),
                "status", order.getStatus().name());
    }

    public String classifyDelayReason(Order order) {
        if (order.getStatus() == OrderStatus.PLACED) {
            return order.getPaymentStatus().name().equals("PENDING")
                    ? "WAITING_FOR_PAYMENT" : "ORDER_PENDING";
        }
        if (order.getStatus() == OrderStatus.ACCEPTED) return "RESTAURANT_PREPARATION";
        if (order.getStatus() == OrderStatus.READY && order.getRiderId() == null) return "RIDER_DISPATCH";
        if (order.getStatus() == OrderStatus.PICKED_UP) return "IN_TRANSIT";
        if (order.getStatus() == OrderStatus.DELIVERED) return "DELIVERED";
        return "RESTAURANT_PREPARATION";
    }

    private Order getOrderForTool(Actor actor, String orderId) {
        Order order;
        if (orderId != null && !orderId.isBlank()) {
            order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Order not found"));
        } else {
            order = orderRepository.findAll().stream()
                    .filter(candidate -> candidate.getCustomerId().equals(actor.getId()))
                    .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                    .findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "No order associated with this customer"));
        }
        if (actor.getRole() == Role.CUSTOMER
                && !order.getCustomerId().equals(actor.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Cannot ask about another customer order");
        }
        return order;
    }

    private String getRiderLocation(Order order) {
        if (order.getRiderId() == null) return "No rider is assigned yet.";
        Object position;
        try {
            position = riderLocationService.getLatestPosition(order.getRiderId());
        } catch (RuntimeException exception) {
            position = null;
        }
        if (position == null) return "Rider " + order.getRiderId()
                + " is assigned, but no current location is available.";
        return "Rider " + order.getRiderId() + " current location: " + position + ".";
    }
}
