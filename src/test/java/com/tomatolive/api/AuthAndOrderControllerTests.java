package com.tomatolive.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tomatolive.domain.Actor;
import com.tomatolive.domain.Order;
import com.tomatolive.domain.OrderStatus;
import com.tomatolive.domain.PaymentStatus;
import com.tomatolive.domain.Role;
import com.tomatolive.repository.ActorRepository;
import com.tomatolive.repository.OrderIdempotencyRepository;
import com.tomatolive.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndOrderControllerTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private ActorRepository actorRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private OrderIdempotencyRepository idempotencyRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        idempotencyRepository.deleteAll();
        orderRepository.deleteAll();
        actorRepository.deleteAll();
        actorRepository.save(new Actor("customer-1", Role.CUSTOMER,
                passwordEncoder.encode("secret123")));
        actorRepository.save(new Actor("customer-2", Role.CUSTOMER,
                passwordEncoder.encode("secret123")));
        actorRepository.save(new Actor("restaurant-1", Role.RESTAURANT,
                passwordEncoder.encode("secret123")));
        actorRepository.save(new Actor("rider-1", Role.RIDER,
                passwordEncoder.encode("secret123")));
        actorRepository.save(new Actor("admin-1", Role.ADMIN,
                passwordEncoder.encode("secret123")));
    }

    @Test
    void loginReturnsJwtForFourRoleActor() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"customer-1\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.token").isString());
    }

    @Test
    void invalidCredentialsUseConsistentErrorFormat() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"customer-1\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void unknownActorUsesConsistentUnauthorizedFormat() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"missing\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void unauthorizedOrderRequestIsRejected() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .header("Idempotency-Key", "unauth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"restaurantId\":\"restaurant-1\",\"items\":[{\"name\":\"pizza\"}],\"total\":500}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    @WithMockUser(username = "customer-1", roles = "CUSTOMER")
    void duplicateIdempotencyRequestReturnsSameOrder() throws Exception {
        Map<String, Object> body = Map.of(
                "restaurantId", "restaurant-1",
                "items", List.of(Map.of("name", "pizza")),
                "total", 500,
                "deliveryAddress", "Bengaluru");

        String first = mockMvc.perform(post("/api/orders")
                        .header("Idempotency-Key", "duplicate-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andReturn().getResponse().getContentAsString();
        String orderId = objectMapper.readTree(first).get("id").asText();

        mockMvc.perform(post("/api/orders")
                        .header("Idempotency-Key", "duplicate-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(orderId));
    }

    @Test
    @WithMockUser(username = "customer-1", roles = "CUSTOMER")
    void customerCannotViewAnotherCustomerOrder() throws Exception {
        Order order = new Order(UUID.randomUUID().toString(), "customer-2", "restaurant-1",
                BigDecimal.valueOf(300));
        orderRepository.save(order);

        mockMvc.perform(get("/api/orders/" + order.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    @WithMockUser(username = "customer-1", roles = "CUSTOMER")
    void illegalTransitionIsRejected() throws Exception {
        Order order = new Order(UUID.randomUUID().toString(), "customer-1", "restaurant-1",
                BigDecimal.valueOf(300));
        orderRepository.save(order);

        mockMvc.perform(post("/api/orders/" + order.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));
    }

    @Test
    @WithMockUser(username = "customer-1", roles = "CUSTOMER")
    void paymentRequiredBeforeAccepted() throws Exception {
        Order order = new Order(UUID.randomUUID().toString(), "customer-1", "restaurant-1",
                BigDecimal.valueOf(300));
        orderRepository.save(order);

        mockMvc.perform(post("/api/orders/" + order.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACCEPTED\"}"))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.error.code").value("PAYMENT_REQUIRED"));
    }

    @Test
    @WithMockUser(username = "restaurant-1", roles = "RESTAURANT")
    void restaurantCanMarkPaidAcceptedOrderReady() throws Exception {
        Order order = new Order(UUID.randomUUID().toString(), "customer-1", "restaurant-1",
                BigDecimal.valueOf(300));
        order.setPaymentStatus(PaymentStatus.SUCCEEDED);
        order.setStatus(OrderStatus.ACCEPTED);
        orderRepository.save(order);

        mockMvc.perform(post("/api/orders/" + order.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"READY\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY"));
    }
}
