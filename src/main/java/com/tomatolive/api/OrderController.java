package com.tomatolive.api;

import com.tomatolive.dto.CreateOrderRequest;
import com.tomatolive.dto.OrderResponse;
import com.tomatolive.dto.OrderStatusRequest;
import com.tomatolive.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public OrderResponse create(Authentication authentication,
                                @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                @Valid @RequestBody CreateOrderRequest request) {
        return orderService.toResponse(orderService.create(authentication, idempotencyKey, request));
    }

    @PostMapping("/{id}/status")
    public OrderResponse status(Authentication authentication,
                                @PathVariable String id,
                                @Valid @RequestBody OrderStatusRequest request) {
        String role = authentication.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        return orderService.toResponse(orderService.updateStatus(id, authentication, role, request));
    }

    @GetMapping("/{id}")
    public OrderResponse get(Authentication authentication, @PathVariable String id) {
        return orderService.toResponse(orderService.get(id, authentication));
    }
}
