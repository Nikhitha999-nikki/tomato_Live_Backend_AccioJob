package com.tomatolive.service;

import com.tomatolive.dto.LocationRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.GeoOperations;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RiderLocationServiceTests {
    private RedisTemplate<String, Object> redisTemplate;
    private GeoOperations<String, Object> geoOperations;
    private HashOperations<String, Object, Object> hashOperations;
    private RiderLocationService service;

    @BeforeEach
    void setUp() {
        redisTemplate = mock(RedisTemplate.class);
        geoOperations = mock(GeoOperations.class);
        hashOperations = mock(HashOperations.class);
        when(redisTemplate.opsForGeo()).thenReturn(geoOperations);
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        service = new RiderLocationService(redisTemplate);
    }

    @Test
    void pingWritesRiderGeoAndLastSeen() {
        service.ping("rider-1", new LocationRequest(12.9716, 77.5946));
        verify(geoOperations).add(eq(RiderLocationService.GEO_KEY), any(), eq("rider-1"));
        verify(hashOperations).put(eq(RiderLocationService.LAST_SEEN_HASH),
                eq("rider-1"), any());
    }

    @Test
    void riderIsOfflineAfterSixtySeconds() {
        when(hashOperations.get(RiderLocationService.LAST_SEEN_HASH, "rider-1"))
                .thenReturn(Long.toString(Instant.now().getEpochSecond() - 59));
        assertTrue(service.isOnline("rider-1"));

        when(hashOperations.get(RiderLocationService.LAST_SEEN_HASH, "rider-1"))
                .thenReturn(Long.toString(Instant.now().getEpochSecond() - 61));
        assertFalse(service.isOnline("rider-1"));
    }
}
