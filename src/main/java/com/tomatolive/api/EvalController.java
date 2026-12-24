package com.tomatolive.api;

import com.tomatolive.domain.Actor;
import com.tomatolive.domain.Role;
import com.tomatolive.domain.RiderProfile;
import com.tomatolive.dto.EvalActorsRequest;
import com.tomatolive.dto.LocationRequest;
import com.tomatolive.repository.ActorRepository;
import com.tomatolive.repository.RiderProfileRepository;
import com.tomatolive.security.JwtService;
import com.tomatolive.service.RiderLocationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/eval")
public class EvalController {
    private final boolean enabled;
    private final ActorRepository actorRepository;
    private final RiderProfileRepository riderProfileRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final RiderLocationService riderLocationService;

    public EvalController(@Value("${eval.enabled:false}") boolean enabled,
                          ActorRepository actorRepository,
                          RiderProfileRepository riderProfileRepository,
                          JwtService jwtService,
                          PasswordEncoder passwordEncoder,
                          RiderLocationService riderLocationService) {
        this.enabled = enabled;
        this.actorRepository = actorRepository;
        this.riderProfileRepository = riderProfileRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.riderLocationService = riderLocationService;
    }

    @PostMapping("/actors")
    public Map<String, Object> createActors(@Valid @RequestBody EvalActorsRequest request) {
        if (!enabled) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Eval actor creation is disabled");
        }
        int capacity = request.rider_capacity() == null ? 2 : request.rider_capacity();
        if (capacity < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "rider_capacity must be at least 1");
        }
        LocationRequest near = request.near() == null
                ? new LocationRequest(12.9716, 77.5946)
                : request.near();
        String sharedPasswordHash = passwordEncoder.encode("eval-secret");

        List<Map<String, Object>> riders = new ArrayList<>();
        for (int i = 0; i < request.riders(); i++) {
            String id = UUID.randomUUID().toString();
            Actor actor = actorRepository.save(new Actor(
                    id, Role.RIDER, sharedPasswordHash));
            riderProfileRepository.save(new RiderProfile(id, capacity));
            try {
                riderLocationService.ping(id,
                        new LocationRequest(near.lat() + i * 0.0001,
                                near.lng() + i * 0.0001));
                riderLocationService.putLatestPosition(id,
                        new LocationRequest(near.lat() + i * 0.0001,
                                near.lng() + i * 0.0001));
            } catch (RuntimeException ignored) {
                // Actor creation remains valid even if Redis is temporarily unavailable.
            }
            riders.add(Map.of(
                    "id", id,
                    "token", jwtService.createToken(actor),
                    "capacity", capacity));
        }

        List<Map<String, String>> restaurants = new ArrayList<>();
        for (int i = 0; i < request.restaurants(); i++) {
            String id = UUID.randomUUID().toString();
            Actor actor = actorRepository.save(new Actor(
                    id, Role.RESTAURANT, sharedPasswordHash));
            restaurants.add(Map.of("id", id, "token", jwtService.createToken(actor)));
        }

        List<Map<String, String>> customers = new ArrayList<>();
        for (int i = 0; i < request.customers(); i++) {
            String id = UUID.randomUUID().toString();
            Actor actor = actorRepository.save(new Actor(
                    id, Role.CUSTOMER, sharedPasswordHash));
            customers.add(Map.of("id", id, "token", jwtService.createToken(actor)));
        }
        return Map.of("riders", riders, "restaurants", restaurants, "customers", customers);
    }
}
