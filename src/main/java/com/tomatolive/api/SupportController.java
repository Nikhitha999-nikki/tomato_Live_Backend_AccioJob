package com.tomatolive.api;

import com.tomatolive.dto.SupportRequest;
import com.tomatolive.repository.OrderRepository;
import com.tomatolive.service.SupportService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/support")
public class SupportController {
    private final SupportService supportService;
    private final OrderRepository orderRepository;

    public SupportController(SupportService supportService,
                             OrderRepository orderRepository) {
        this.supportService = supportService;
        this.orderRepository = orderRepository;
    }

    @PostMapping("/ask")
    public Map<String, Object> ask(Authentication authentication,
                                   @Valid @RequestBody SupportRequest request) {
        return supportService.ask(authentication.getName(),
                request.question(), request.orderId());
    }

    @PostMapping("/classify-delay")
    public Map<String, Object> classifyDelay(Authentication authentication,
                                             @Valid @RequestBody SupportRequest request) {
        Map<String, Object> answer = supportService.ask(
                authentication.getName(), "why is my order late?", request.orderId());
        String status = answer.get("status").toString();
        return Map.of(
                "orderId", answer.get("orderId"),
                "status", status,
                "classification", answer.get("answer").toString());
    }
}
