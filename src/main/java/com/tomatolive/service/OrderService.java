package com.tomatolive.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tomatolive.domain.Actor;
import com.tomatolive.domain.Order;
import com.tomatolive.domain.OrderIdempotency;
import com.tomatolive.domain.OrderStatus;
import com.tomatolive.domain.PaymentStatus;
import com.tomatolive.domain.Role;
import com.tomatolive.dto.CreateOrderRequest;
import com.tomatolive.dto.OrderResponse;
import com.tomatolive.dto.OrderStatusRequest;
import com.tomatolive.repository.ActorRepository;
import com.tomatolive.repository.OrderIdempotencyRepository;
import com.tomatolive.repository.OrderRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.UUID;

@Service
public class OrderService {
    private final OrderRepository orderRepository;
    private final OrderIdempotencyRepository idempotencyRepository;
    private final ActorRepository actorRepository;
    private final ObjectMapper objectMapper;
    private final DispatchService dispatchService;
    private final TrackingService trackingService;

    public OrderService(OrderRepository orderRepository,
                        OrderIdempotencyRepository idempotencyRepository,
                        ActorRepository actorRepository,
                        ObjectMapper objectMapper,
                        DispatchService dispatchService,
                        TrackingService trackingService) {
        this.orderRepository = orderRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.actorRepository = actorRepository;
        this.objectMapper = objectMapper;
        this.dispatchService = dispatchService;
        this.trackingService = trackingService;
    }

    @Transactional
    public Order create(Principal principal, String idempotencyKey, CreateOrderRequest request) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key header is required");
        }
        var existing = idempotencyRepository.findById(idempotencyKey);
        if (existing.isPresent()) {
            return orderRepository.findById(existing.get().getOrderId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                            "Idempotent order could not be loaded"));
        }

        Actor customer = actorRepository.findById(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid actor"));
        if (customer.getRole() != Role.CUSTOMER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only customers can create orders");
        }
        Actor restaurant = actorRepository.findById(request.restaurantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));
        if (restaurant.getRole() != Role.RESTAURANT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "restaurantId must refer to a restaurant");
        }

        String orderId = UUID.randomUUID().toString();
        Order order = new Order(orderId, customer.getId(), restaurant.getId(), request.total());
        order.setDeliveryAddress(request.deliveryAddress());
        if (request.restaurantLocation() != null) {
            order.setRestaurantLocation(request.restaurantLocation().lat(), request.restaurantLocation().lng());
        }
        if (request.deliveryLocation() != null) {
            order.setDeliveryLocation(request.deliveryLocation().lat(), request.deliveryLocation().lng());
        }
        try {
            order.setItemsJson(objectMapper.writeValueAsString(request.items()));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize order items", exception);
        }

        order = orderRepository.saveAndFlush(order);
        try {
            idempotencyRepository.saveAndFlush(new OrderIdempotency(idempotencyKey, order.getId()));
        } catch (DataIntegrityViolationException exception) {
            return idempotencyRepository.findById(idempotencyKey)
                    .flatMap(record -> orderRepository.findById(record.getOrderId()))
                    .orElseThrow(() -> exception);
        }
        return order;
    }

    @Transactional(readOnly = true)
    public Order get(String orderId, Principal principal) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        Actor actor = actorRepository.findById(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid actor"));
        if (actor.getRole() == Role.CUSTOMER && !order.getCustomerId().equals(actor.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot view this order");
        }
        if (actor.getRole() == Role.RESTAURANT && !order.getRestaurantId().equals(actor.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot view this order");
        }
        if (actor.getRole() == Role.RIDER && (order.getRiderId() == null
                || !order.getRiderId().equals(actor.getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot view this order");
        }
        return order;
    }

    @Transactional
    public Order updateStatus(String orderId, Principal principal, String role,
                              OrderStatusRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        OrderStatus target;
        try {
            target = OrderStatus.valueOf(request.status().trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Unknown order status: " + request.status());
        }

        boolean legal = switch (target) {
            case ACCEPTED -> order.getStatus() == OrderStatus.PLACED;
            case READY -> order.getStatus() == OrderStatus.ACCEPTED;
            case PICKED_UP -> order.getStatus() == OrderStatus.READY;
            case DELIVERED -> order.getStatus() == OrderStatus.PICKED_UP;
            case CANCELLED -> order.getStatus() == OrderStatus.PLACED
                    || order.getStatus() == OrderStatus.ACCEPTED
                    || order.getStatus() == OrderStatus.READY;
            default -> false;
        };
        if (!legal) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot transition " + order.getStatus() + " to " + target);
        }
        if (target == OrderStatus.ACCEPTED
                && order.getPaymentStatus() != PaymentStatus.SUCCEEDED) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                    "Payment has not succeeded");
        }

        enforceRole(order, principal, role, target);
        order.setStatus(target);
        order.touch();
        order = orderRepository.save(order);
        if (target == OrderStatus.READY) {
            dispatchService.publishReady(order.getId());
        }
        trackingService.publish(order.getId(), "status", java.util.Map.of(
                "orderId", order.getId(),
                "status", target.name(),
                "riderId", order.getRiderId() == null ? "" : order.getRiderId(),
                "etaSeconds", order.getEtaSeconds() == null ? 0 : order.getEtaSeconds()));
        return order;
    }

    public OrderResponse toResponse(Order order) {
        try {
            JsonNode items = objectMapper.readTree(order.getItemsJson());
            return OrderResponse.from(order, items);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not deserialize order items", exception);
        }
    }

    private void enforceRole(Order order, Principal principal, String role, OrderStatus target) {
        Role actorRole = Role.valueOf(role);
        if (actorRole == Role.CUSTOMER) {
            if (target != OrderStatus.CANCELLED || !order.getCustomerId().equals(principal.getName())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Customers may only cancel their own orders");
            }
        } else if (actorRole == Role.RESTAURANT) {
            if (target != OrderStatus.READY || !order.getRestaurantId().equals(principal.getName())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "This restaurant cannot perform that transition");
            }
        } else if (actorRole == Role.RIDER) {
            if ((target != OrderStatus.PICKED_UP && target != OrderStatus.DELIVERED)
                    || order.getRiderId() == null
                    || !order.getRiderId().equals(principal.getName())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "This rider cannot perform that transition");
            }
        } else if (actorRole != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Role cannot update order status");
        }
    }
}
