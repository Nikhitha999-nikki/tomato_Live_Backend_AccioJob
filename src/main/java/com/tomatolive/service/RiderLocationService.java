package com.tomatolive.service;

import com.tomatolive.dto.LocationRequest;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

@Service
public class RiderLocationService {
    public static final String GEO_KEY = "riders:geo";
    public static final String LAST_SEEN_HASH = "riders:lastSeen";

    private final RedisTemplate<String, Object> redisTemplate;

    public RiderLocationService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void ping(String riderId, LocationRequest location) {
        redisTemplate.opsForGeo().add(GEO_KEY, new Point(location.lng(), location.lat()), riderId);
        redisTemplate.opsForHash().put(LAST_SEEN_HASH, riderId,
                Long.toString(Instant.now().getEpochSecond()));
    }

    public void putLatestPosition(String riderId, LocationRequest location) {
        redisTemplate.opsForHash().put("riders:positions", riderId,
                location.lat() + "," + location.lng());
    }

    public boolean isOnline(String riderId) {
        Object value = redisTemplate.opsForHash().get(LAST_SEEN_HASH, riderId);
        if (value == null) return false;
        long lastSeen = Long.parseLong(value.toString());
        return Instant.now().getEpochSecond() - lastSeen < 60;
    }

    public Object getLatestPosition(String riderId) {
        return redisTemplate.opsForHash().get("riders:positions", riderId);
    }

    public List<String> findNearest(LocationRequest location, double radiusKm, int limit) {
        Circle area = new Circle(
                new Point(location.lng(), location.lat()),
                new Distance(radiusKm, Metrics.KILOMETERS));
        RedisGeoCommands.GeoRadiusCommandArgs args =
                RedisGeoCommands.GeoRadiusCommandArgs.newGeoRadiusArgs().sortAscending().limit(limit);
        try {
            GeoResults<RedisGeoCommands.GeoLocation<Object>> results =
                    redisTemplate.opsForGeo().radius(GEO_KEY, area, args);
            if (results == null) return Collections.emptyList();
            return results.getContent().stream()
                    .map(GeoResult::getContent)
                    .map(RedisGeoCommands.GeoLocation::getName)
                    .map(Object::toString)
                    .filter(this::isOnline)
                    .limit(limit)
                    .toList();
        } catch (RuntimeException exception) {
            throw new IllegalStateException("Redis GEO is unavailable", exception);
        }
    }
}
