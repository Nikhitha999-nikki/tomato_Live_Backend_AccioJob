package com.tomatolive.service;

import com.tomatolive.domain.DispatchOffer;
import com.tomatolive.domain.OfferStatus;
import com.tomatolive.domain.Order;
import com.tomatolive.domain.OrderStatus;
import com.tomatolive.domain.RiderAssignment;
import com.tomatolive.dto.LocationRequest;
import com.tomatolive.repository.DispatchOfferRepository;
import com.tomatolive.repository.OrderRepository;
import com.tomatolive.repository.RiderAssignmentRepository;
import com.tomatolive.repository.RiderProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DispatchService {
    private static final Logger log = LoggerFactory.getLogger(DispatchService.class);
    public static final String STREAM_KEY = "dispatch:ready";

    private final RedisTemplate<String, Object> redisTemplate;
    private final RiderLocationService locationService;
    private final OrderRepository orderRepository;
    private final DispatchOfferRepository offerRepository;
    private final RiderAssignmentRepository assignmentRepository;
    private final RiderProfileRepository riderProfileRepository;

    public DispatchService(RedisTemplate<String, Object> redisTemplate,
                           RiderLocationService locationService,
                           OrderRepository orderRepository,
                           DispatchOfferRepository offerRepository,
                           RiderAssignmentRepository assignmentRepository,
                           RiderProfileRepository riderProfileRepository) {
        this.redisTemplate = redisTemplate;
        this.locationService = locationService;
        this.orderRepository = orderRepository;
        this.offerRepository = offerRepository;
        this.assignmentRepository = assignmentRepository;
        this.riderProfileRepository = riderProfileRepository;
    }

    public void publishReady(String orderId) {
        try {
            redisTemplate.opsForStream().add(
                    StreamRecords.newRecord()
                            .ofMap(Map.of("orderId", orderId))
                            .withStreamKey(STREAM_KEY));
        } catch (RuntimeException exception) {
            log.warn("Could not publish READY order {} to Redis dispatch stream", orderId, exception);
        }
    }

    @Scheduled(fixedDelay = 1000)
    public void processDispatchStream() {
        try {
            expireOffers();
            List<MapRecord<String, Object, Object>> records =
                    redisTemplate.opsForStream().range(STREAM_KEY, Range.unbounded());
            if (records != null) {
                for (MapRecord<String, Object, Object> record : records) {
                    Object orderId = record.getValue().get("orderId");
                    if (orderId != null) {
                        dispatchOne(orderId.toString());
                        redisTemplate.opsForStream().delete(STREAM_KEY, record.getId());
                    }
                }
            }
            // Fallback reconciliation: a worker crash or lost stream publication
            // cannot leave a READY order undispatched indefinitely.
            for (Order order : orderRepository.findByStatus(OrderStatus.READY)) {
                dispatchOne(order.getId());
            }
        } catch (RuntimeException exception) {
            log.warn("Dispatch stream is unavailable; will retry", exception);
        }
    }

    @Transactional
    public void expireOffers() {
        Instant now = Instant.now();
        for (DispatchOffer offer : offerRepository.findAll()) {
            if (offer.getStatus() == OfferStatus.PENDING && offer.getExpiresAt().isBefore(now)) {
                offer.setStatus(OfferStatus.EXPIRED);
                offerRepository.save(offer);
                dispatchOne(offer.getOrderId());
            }
        }
    }

    @Transactional
    public void dispatchOne(String orderId) {
        Order order = orderRepository.findById(orderId).orElse(null);
        if (order == null || order.getStatus() != OrderStatus.READY || order.getRiderId() != null) return;
        if (!offerRepository.findByOrderIdAndStatus(orderId, OfferStatus.PENDING).isEmpty()) return;
        if (order.getRestaurantLat() == null || order.getRestaurantLng() == null) return;

        LocationRequest restaurant =
                new LocationRequest(order.getRestaurantLat(), order.getRestaurantLng());
        List<String> candidates;
        try {
            candidates = locationService.findNearest(restaurant, 10, 100);
        } catch (IllegalStateException exception) {
            log.warn("Cannot dispatch order {} because Redis GEO is unavailable", orderId, exception);
            return;
        }

        for (String riderId : candidates) {
            if (offerRepository.findByOrderIdAndRiderId(orderId, riderId).isPresent()) continue;
            var profile = riderProfileRepository.findById(riderId).orElse(null);
            if (profile == null) continue;
            if (assignmentRepository.countByRiderIdAndActiveTrue(riderId) >= profile.getCapacity()) continue;

            DispatchOffer offer = new DispatchOffer(
                    UUID.randomUUID().toString(),
                    orderId,
                    riderId,
                    Instant.now().plusSeconds(30));
            offerRepository.save(offer);
            return;
        }
    }

    @Transactional
    public DispatchOffer accept(String riderId, String offerId) {
        DispatchOffer offer = offerRepository.findByIdForUpdate(offerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offer not found"));
        if (!offer.getRiderId().equals(riderId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Offer belongs to another rider");
        }
        if (offer.getExpiresAt().isBefore(Instant.now())) {
            if (offer.getStatus() == OfferStatus.PENDING) {
                offer.setStatus(OfferStatus.EXPIRED);
                offerRepository.save(offer);
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Offer expired");
        }
        if (offer.getStatus() != OfferStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Offer is no longer available");
        }
        if (!locationService.isOnline(riderId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Rider is offline");
        }

        Order order = orderRepository.findByIdForUpdate(offer.getOrderId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        if (order.getStatus() != OrderStatus.READY || order.getRiderId() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Order is no longer available");
        }

        var rider = riderProfileRepository.findByIdForUpdate(riderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "Rider profile not found"));
        if (assignmentRepository.countByRiderIdAndActiveTrue(riderId) >= rider.getCapacity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Rider has reached capacity");
        }
        if (assignmentRepository.findByOrderId(order.getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Order is already assigned");
        }

        try {
            offer.setStatus(OfferStatus.ACCEPTED);
            offerRepository.saveAndFlush(offer);
            RiderAssignment assignment = new RiderAssignment(
                    UUID.randomUUID().toString(), order.getId(), riderId);
            assignmentRepository.saveAndFlush(assignment);
            order.setRiderId(riderId);
            order.touch();
            orderRepository.save(order);
            return offer;
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Assignment race prevented double assignment", exception);
        }
    }
}
