package com.tomatolive.api;

import com.tomatolive.dto.LocationRequest;
import com.tomatolive.service.RiderLocationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import com.tomatolive.repository.OrderRepository;
import com.tomatolive.domain.Order;
import com.tomatolive.service.TrackingService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/riders")
public class RiderLocationController {
    private final RiderLocationService riderLocationService;
    private final OrderRepository orderRepository;
    private final TrackingService trackingService;
    private static final double ETA_SPEED_KMH =
            25.0;

    public RiderLocationController(RiderLocationService riderLocationService,
                                   OrderRepository orderRepository,
                                   TrackingService trackingService) {
        this.riderLocationService = riderLocationService;
        this.orderRepository = orderRepository;
        this.trackingService = trackingService;
    }

    @PostMapping("/{id}/location")
    @PreAuthorize("hasRole('RIDER')")
    public Map<String, Object> ping(@PathVariable String id,
                                    Authentication authentication,
                                    @Valid @RequestBody LocationRequest location) {
        if (!authentication.getName().equals(id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Cannot update another rider location");
        }
        riderLocationService.ping(id, location);
        riderLocationService.putLatestPosition(id, location);
        for (Order order : orderRepository.findAll()) {
            if (!id.equals(order.getRiderId()) || order.getDeliveryLat() == null
                    || order.getDeliveryLng() == null) continue;
            double distanceKm = haversineKm(location.lat(), location.lng(),
                    order.getDeliveryLat(), order.getDeliveryLng());
            int etaSeconds = (int) Math.max(30, Math.round(distanceKm / ETA_SPEED_KMH * 3600));
            order.setEtaSeconds(etaSeconds);
            order.touch();
            orderRepository.save(order);
            trackingService.publish(order.getId(), "location", Map.of(
                    "orderId", order.getId(),
                    "riderId", id,
                    "lat", location.lat(),
                    "lng", location.lng(),
                    "etaSeconds", etaSeconds));
        }
        return Map.of("ok", true, "riderId", id,
                "lat", location.lat(), "lng", location.lng());
    }

    private double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 6371.0 * 2 * Math.asin(Math.sqrt(a));
    }
}
