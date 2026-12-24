package com.tomatolive.api;

import com.tomatolive.service.PaymentService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Parameter;

import java.util.Map;

@RestController
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/api/payments/webhook")
    public Map<String, Object> webhook(
            @Parameter(required = true, description = "Payment signature header")
            @RequestHeader(value = "X-Signature", required = false) String signature,
            @RequestBody String rawBody) {
        boolean duplicate = paymentService.process(rawBody, signature);
        return Map.of("received", true, "duplicate", duplicate);
    }
}
