package com.tomatolive.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tomatolive.domain.Order;
import com.tomatolive.domain.OrderStatus;
import com.tomatolive.domain.PaymentEvent;
import com.tomatolive.domain.PaymentStatus;
import com.tomatolive.repository.OrderRepository;
import com.tomatolive.repository.PaymentEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Service
public class PaymentService {
    private final ObjectMapper objectMapper;
    private final OrderRepository orderRepository;
    private final PaymentEventRepository paymentEventRepository;
    private final TrackingService trackingService;
    private final String webhookSecret;

    public PaymentService(ObjectMapper objectMapper,
                          OrderRepository orderRepository,
                          PaymentEventRepository paymentEventRepository,
                          TrackingService trackingService,
                          @Value("${payment.webhook-secret}") String webhookSecret) {
        this.objectMapper = objectMapper;
        this.orderRepository = orderRepository;
        this.paymentEventRepository = paymentEventRepository;
        this.trackingService = trackingService;
        this.webhookSecret = webhookSecret;
    }

    @Transactional
    public boolean process(String rawBody, String signatureHeader) {
        verifySignature(rawBody, signatureHeader);

        JsonNode body;
        try {
            body = objectMapper.readTree(rawBody);
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid webhook JSON");
        }
        if (!body.hasNonNull("id") || !body.hasNonNull("type")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Payment event id and type are required");
        }
        String eventId = body.get("id").asText();
        String type = body.get("type").asText();
        if (paymentEventRepository.existsById(eventId)) return true;
        if (!"payment.succeeded".equals(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Unsupported payment event");
        }
        JsonNode data = body.get("data");
        if (data == null || !data.hasNonNull("order_id") || !data.hasNonNull("amount")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Payment data is incomplete");
        }

        String orderId = data.get("order_id").asText();
        BigDecimal amount = data.get("amount").decimalValue();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Order not found"));
        if (order.getTotal().compareTo(amount) != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Payment amount does not match order total");
        }

        try {
            paymentEventRepository.saveAndFlush(
                    new PaymentEvent(eventId, type, orderId, amount));
        } catch (DataIntegrityViolationException exception) {
            return true;
        }

        order.setPaymentStatus(PaymentStatus.SUCCEEDED);
        order.setPaymentEventId(eventId);
        if (order.getStatus() == OrderStatus.PLACED) {
            order.setStatus(OrderStatus.ACCEPTED);
        }
        order.touch();
        orderRepository.save(order);
        trackingService.publish(orderId, "status", java.util.Map.of(
                "orderId", orderId,
                "status", order.getStatus().name(),
                "paymentStatus", "SUCCEEDED",
                "riderId", order.getRiderId() == null ? "" : order.getRiderId(),
                "etaSeconds", order.getEtaSeconds() == null ? 0 : order.getEtaSeconds()));
        return false;
    }

    private void verifySignature(String rawBody, String signatureHeader) {
        if (signatureHeader == null || signatureHeader.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Payment signature is missing");
        }
        String timestampText = null;
        String suppliedHex = null;
        for (String part : signatureHeader.split(",")) {
            String[] pair = part.trim().split("=", 2);
            if (pair.length == 2) {
                if ("t".equals(pair[0])) timestampText = pair[1];
                if ("v1".equals(pair[0])) suppliedHex = pair[1];
            }
        }
        if (timestampText == null || suppliedHex == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Invalid payment signature format");
        }

        long timestamp;
        try {
            timestamp = Long.parseLong(timestampText);
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Invalid payment signature timestamp");
        }
        if (Math.abs(Instant.now().getEpochSecond() - timestamp) > 300) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Payment signature is stale");
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                    webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal(
                    (timestampText + "." + rawBody).getBytes(StandardCharsets.UTF_8));
            byte[] supplied = hexDecode(suppliedHex);
            if (!java.security.MessageDigest.isEqual(expected, supplied)) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Invalid payment signature");
            }
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Invalid payment signature");
        }
    }

    private byte[] hexDecode(String hex) {
        if (hex.length() % 2 != 0) throw new IllegalArgumentException();
        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            int index = i * 2;
            bytes[i] = (byte) ((Character.digit(hex.charAt(index), 16) << 4)
                    + Character.digit(hex.charAt(index + 1), 16));
        }
        return bytes;
    }
}
