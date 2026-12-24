package com.tomatolive.service;

import com.tomatolive.domain.DispatchOffer;
import com.tomatolive.domain.Order;
import com.tomatolive.domain.OrderStatus;
import com.tomatolive.domain.RiderAssignment;
import com.tomatolive.domain.RiderProfile;
import com.tomatolive.repository.DispatchOfferRepository;
import com.tomatolive.repository.OrderRepository;
import com.tomatolive.repository.RiderAssignmentRepository;
import com.tomatolive.repository.RiderProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class ScaleConcurrencyTests {
    @Autowired private DispatchService dispatchService;
    @Autowired private DispatchOfferRepository offerRepository;
    @Autowired private RiderAssignmentRepository assignmentRepository;
    @Autowired private RiderProfileRepository riderProfileRepository;
    @Autowired private OrderRepository orderRepository;
    @MockBean private RiderLocationService locationService;

    @BeforeEach
    void setUp() {
        assignmentRepository.deleteAll();
        offerRepository.deleteAll();
        orderRepository.deleteAll();
        riderProfileRepository.deleteAll();
        when(locationService.isOnline(anyString())).thenReturn(true);
    }

    @Test
    void oneHundredRidersAndThreeHundredOrdersHaveNoDoubleAssignmentsOrCapacityViolations()
            throws Exception {
        for (int i = 0; i < 100; i++) {
            riderProfileRepository.save(new RiderProfile("rider-" + i, 2));
        }

        List<RiderAssignment> assignments = new ArrayList<>();
        List<RiderAssignment> successfulAssignments = new ArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(40);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < 300; i++) {
            Order order = new Order(UUID.randomUUID().toString(),
                    "customer-" + i, "restaurant-1", BigDecimal.valueOf(300));
            order.setStatus(OrderStatus.READY);
            orderRepository.save(order);
            int riderIndex = i % 100;
            String riderId = "rider-" + riderIndex;
            DispatchOffer offer = offerRepository.save(new DispatchOffer(
                    UUID.randomUUID().toString(), order.getId(), riderId,
                    Instant.now().plusSeconds(30)));
            futures.add(pool.submit(() -> {
                try {
                    dispatchService.accept(riderId, offer.getId());
                    synchronized (successfulAssignments) {
                        successfulAssignments.add(new RiderAssignment(
                                UUID.randomUUID().toString(), order.getId(), riderId));
                    }
                } catch (Exception ignored) {
                }
            }));
        }
        for (Future<?> future : futures) future.get(30, TimeUnit.SECONDS);
        pool.shutdownNow();

        long persistedAssignments = assignmentRepository.count();
        assertEquals(persistedAssignments, successfulAssignments.size());
        assertTrue(persistedAssignments <= 300);

        long distinctAssignedOrders = assignmentRepository.findAll().stream()
                .map(RiderAssignment::getOrderId)
                .distinct()
                .count();
        assertEquals(persistedAssignments, distinctAssignedOrders);

        for (int i = 0; i < 100; i++) {
            assertTrue(assignmentRepository.countByRiderIdAndActiveTrue("rider-" + i) <= 2);
        }
    }
}
