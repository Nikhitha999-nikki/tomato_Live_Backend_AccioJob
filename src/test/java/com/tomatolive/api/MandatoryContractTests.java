package com.tomatolive.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tomatolive.domain.Actor;
import com.tomatolive.domain.DispatchOffer;
import com.tomatolive.domain.OfferStatus;
import com.tomatolive.domain.Order;
import com.tomatolive.domain.Role;
import com.tomatolive.repository.ActorRepository;
import com.tomatolive.repository.DispatchOfferRepository;
import com.tomatolive.repository.OrderRepository;
import com.tomatolive.repository.RiderProfileRepository;
import com.tomatolive.service.RiderLocationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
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
class MandatoryContractTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private ActorRepository actorRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private DispatchOfferRepository offerRepository;
    @Autowired private RiderProfileRepository riderProfileRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @MockBean private RiderLocationService riderLocationService;

    @BeforeEach
    void setUp() {
        offerRepository.deleteAll();
        orderRepository.deleteAll();
        riderProfileRepository.deleteAll();
        actorRepository.deleteAll();
        actorRepository.save(new Actor("customer-1", Role.CUSTOMER,
                passwordEncoder.encode("secret123")));
        actorRepository.save(new Actor("restaurant-1", Role.RESTAURANT,
                passwordEncoder.encode("secret123")));
        actorRepository.save(new Actor("rider-1", Role.RIDER,
                passwordEncoder.encode("secret123")));
    }

    @Test
    void evalActorsContractCreatesTokensAndProfiles() throws Exception {
        mockMvc.perform(post("/api/eval/actors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"riders":2,"restaurants":1,"customers":2,
                                 "near":{"lat":12.9716,"lng":77.5946},
                                 "rider_capacity":2}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riders.length()").value(2))
                .andExpect(jsonPath("$.riders[0].id").isString())
                .andExpect(jsonPath("$.riders[0].token").isString())
                .andExpect(jsonPath("$.riders[0].capacity").value(2))
                .andExpect(jsonPath("$.restaurants.length()").value(1))
                .andExpect(jsonPath("$.customers.length()").value(2));
    }

    @Test
    void riderOffersContractReturnsOfferIdAndOrderId() throws Exception {
        Order order = new Order(UUID.randomUUID().toString(), "customer-1", "restaurant-1",
                BigDecimal.valueOf(500));
        orderRepository.save(order);
        DispatchOffer offer = new DispatchOffer(
                "offer-contract", order.getId(), "rider-1",
                Instant.now().plusSeconds(30));
        offerRepository.save(offer);

        String login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"rider-1\",\"password\":\"secret123\"}"))
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(login).get("token").asText();

        mockMvc.perform(get("/api/riders/rider-1/offers")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.offers[0].offer_id").value("offer-contract"))
                .andExpect(jsonPath("$.offers[0].order_id").value(order.getId()));
    }

    @Test
    void supportWhereAndLateUseRealPersistedOrder() throws Exception {
        Order order = new Order("support-order", "customer-1", "restaurant-1",
                BigDecimal.valueOf(500));
        order.setRiderId("rider-1");
        order.setEtaSeconds(600);
        orderRepository.save(order);

        String login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"customer-1\",\"password\":\"secret123\"}"))
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(login).get("token").asText();

        mockMvc.perform(post("/api/support/ask")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"where is my order?\",\"orderId\":\"support-order\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value(
                        "Order support-order is PLACED. Rider rider-1 is assigned, but no current location is available. ETA is 600 seconds."));

        mockMvc.perform(post("/api/support/ask")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"why is my order late?\",\"orderId\":\"support-order\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PLACED"));
    }

    @Test
    void openApiAndMandatoryDocsAreAvailable() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").isString());
        mockMvc.perform(get("/docs"))
                .andExpect(status().isFound());
    }
}
