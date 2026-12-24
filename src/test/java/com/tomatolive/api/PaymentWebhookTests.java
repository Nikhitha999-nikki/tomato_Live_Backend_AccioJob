package com.tomatolive.api;

import com.tomatolive.domain.Order;
import com.tomatolive.repository.OrderRepository;
import com.tomatolive.repository.PaymentEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentWebhookTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private OrderRepository orderRepository;
    @Autowired private PaymentEventRepository paymentEventRepository;

    @BeforeEach
    void setUp() {
        paymentEventRepository.deleteAll();
        orderRepository.deleteAll();
        orderRepository.save(new Order("payment-order", "customer-1", "restaurant-1",
                BigDecimal.valueOf(500)));
    }

    @Test
    void validSignedWebhookSucceedsAndDuplicateIsReplayProtected() throws Exception {
        String raw = "{\"id\":\"event-valid\",\"type\":\"payment.succeeded\",\"data\":{\"order_id\":\"payment-order\",\"amount\":500}}";
        String timestamp = Long.toString(Instant.now().getEpochSecond());
        String signature = sign(timestamp, raw);

        mockMvc.perform(post("/api/payments/webhook")
                        .header("X-Signature", "t=" + timestamp + ",v1=" + signature)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(raw))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.received").value(true))
                .andExpect(jsonPath("$.duplicate").value(false));

        mockMvc.perform(post("/api/payments/webhook")
                        .header("X-Signature", "t=" + timestamp + ",v1=" + signature)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(raw))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicate").value(true));
    }

    @Test
    void forgedSignatureIsRejected() throws Exception {
        String raw = "{\"id\":\"event-forged\",\"type\":\"payment.succeeded\",\"data\":{\"order_id\":\"payment-order\",\"amount\":500}}";
        String timestamp = Long.toString(Instant.now().getEpochSecond());
        mockMvc.perform(post("/api/payments/webhook")
                        .header("X-Signature", "t=" + timestamp + ",v1=000000")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(raw))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void staleTimestampIsRejected() throws Exception {
        String raw = "{\"id\":\"event-stale\",\"type\":\"payment.succeeded\",\"data\":{\"order_id\":\"payment-order\",\"amount\":500}}";
        String timestamp = Long.toString(Instant.now().getEpochSecond() - 301);
        String signature = sign(timestamp, raw);
        mockMvc.perform(post("/api/payments/webhook")
                        .header("X-Signature", "t=" + timestamp + ",v1=" + signature)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(raw))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void amountMismatchIsRejected() throws Exception {
        String raw = "{\"id\":\"event-amount\",\"type\":\"payment.succeeded\",\"data\":{\"order_id\":\"payment-order\",\"amount\":499}}";
        String timestamp = Long.toString(Instant.now().getEpochSecond());
        String signature = sign(timestamp, raw);
        mockMvc.perform(post("/api/payments/webhook")
                        .header("X-Signature", "t=" + timestamp + ",v1=" + signature)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(raw))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("REQUEST_FAILED"));
    }

    @Test
    void missingSignatureIsRejectedAsUnauthorized() throws Exception {
        String raw = "{\"id\":\"event-missing-signature\",\"type\":\"payment.succeeded\",\"data\":{\"order_id\":\"payment-order\",\"amount\":500}}";
        mockMvc.perform(post("/api/payments/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(raw))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    private String sign(String timestamp, String raw) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("whsec_aiopen_r2_test".getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"));
        byte[] bytes = mac.doFinal((timestamp + "." + raw).getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte value : bytes) hex.append(String.format("%02x", value));
        return hex.toString();
    }
}
