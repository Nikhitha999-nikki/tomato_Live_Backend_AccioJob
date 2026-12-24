package com.tomatolive.repository;

import com.tomatolive.domain.RiderProfile;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RiderProfileRepository extends JpaRepository<RiderProfile, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RiderProfile r where r.id = :id")
    Optional<RiderProfile> findByIdForUpdate(@Param("id") String id);
}
