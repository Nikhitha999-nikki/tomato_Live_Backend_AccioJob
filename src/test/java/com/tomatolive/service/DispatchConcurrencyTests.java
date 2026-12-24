package com.tomatolive.service;

import com.tomatolive.domain.DispatchOffer;
import com.tomatolive.domain.Order;
import com.tomatolive.domain.OrderStatus;
import com.tomatolive.domain.OfferStatus;
import com.tomatolive.domain.RiderProfile;
import com.tomatolive.repository.DispatchOfferRepository;
import com.tomatolive.repository.RiderAssignmentRepository;
import com.tomatolive.repository.RiderProfileRepository;
import com.tomatolive.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.Callable;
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
class DispatchConcurrencyTests {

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
    void onlyOneRiderCanAcceptTheSameOrder() throws Exception {
        Order order = new Order(UUID.randomUUID().toString(), "customer-1", "restaurant-1",
                BigDecimal.valueOf(500));
        order.setStatus(OrderStatus.READY);
        orderRepository.save(order);

        riderProfileRepository.save(new RiderProfile("rider-a", 2));
        riderProfileRepository.save(new RiderProfile("rider-b", 2));
        DispatchOffer offerA = offerRepository.save(new DispatchOffer(
                UUID.randomUUID().toString(), order.getId(), "rider-a",
                Instant.now().plusSeconds(30)));
        DispatchOffer offerB = offerRepository.save(new DispatchOffer(
                UUID.randomUUID().toString(), order.getId(), "rider-b",
                Instant.now().plusSeconds(30)));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        Callable<Boolean> acceptA = () -> {
            try {
                dispatchService.accept("rider-a", offerA.getId());
                return true;
            } catch (ResponseStatusException exception) {
                return false;
            }
        };
        Callable<Boolean> acceptB = () -> {
            try {
                dispatchService.accept("rider-b", offerB.getId());
                return true;
            } catch (ResponseStatusException exception) {
                return false;
            }
        };

        Future<Boolean> futureA = pool.submit(acceptA);
        Future<Boolean> futureB = pool.submit(acceptB);
        int successful = (futureA.get(10, TimeUnit.SECONDS) ? 1 : 0)
                + (futureB.get(10, TimeUnit.SECONDS) ? 1 : 0);
        pool.shutdownNow();

        assertEquals(1, successful);
        assertEquals(1, assignmentRepository.count());
        assertTrue(orderRepository.findById(order.getId()).orElseThrow().getRiderId() != null);
    }

    @Test
    void riderCapacityCannotBeExceededUnderConcurrentAcceptance() throws Exception {
        riderProfileRepository.save(new RiderProfile("rider-1", 1));
        Order orderA = new Order(UUID.randomUUID().toString(), "customer-1", "restaurant-1",
                BigDecimal.valueOf(300));
        orderA.setStatus(OrderStatus.READY);
        Order orderB = new Order(UUID.randomUUID().toString(), "customer-1", "restaurant-1",
                BigDecimal.valueOf(300));
        orderB.setStatus(OrderStatus.READY);
        orderRepository.save(orderA);
        orderRepository.save(orderB);
        DispatchOffer offerA = offerRepository.save(new DispatchOffer(
                UUID.randomUUID().toString(), orderA.getId(), "rider-1",
                Instant.now().plusSeconds(30)));
        DispatchOffer offerB = offerRepository.save(new DispatchOffer(
                UUID.randomUUID().toString(), orderB.getId(), "rider-1",
                Instant.now().plusSeconds(30)));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        Callable<Boolean> acceptA = () -> {
            try { dispatchService.accept("rider-1", offerA.getId()); return true; }
            catch (ResponseStatusException exception) { return false; }
        };
        Callable<Boolean> acceptB = () -> {
            try { dispatchService.accept("rider-1", offerB.getId()); return true; }
            catch (ResponseStatusException exception) { return false; }
        };
        int successful = (pool.submit(acceptA).get(10, TimeUnit.SECONDS) ? 1 : 0)
                + (pool.submit(acceptB).get(10, TimeUnit.SECONDS) ? 1 : 0);
        pool.shutdownNow();

        assertEquals(1, successful);
        assertTrue(assignmentRepository.countByRiderIdAndActiveTrue("rider-1") <= 1);
    }

    @Test
    void expiredOfferIsRejectedEvenBeforeScheduledExpiration() {
        Order order = new Order(UUID.randomUUID().toString(), "customer-1", "restaurant-1",
                BigDecimal.valueOf(300));
        order.setStatus(OrderStatus.READY);
        orderRepository.save(order);
        riderProfileRepository.save(new RiderProfile("rider-1", 2));
        DispatchOffer offer = offerRepository.save(new DispatchOffer(
                UUID.randomUUID().toString(), order.getId(), "rider-1",
                Instant.now().minusSeconds(1)));

        ResponseStatusException exception = org.junit.jupiter.api.Assertions.assertThrows(
                ResponseStatusException.class,
                () -> dispatchService.accept("rider-1", offer.getId()));
        assertEquals(409, exception.getStatusCode().value());
    }
}
