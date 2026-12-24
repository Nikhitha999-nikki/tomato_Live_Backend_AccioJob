package com.tomatolive.repository;

import com.tomatolive.domain.RiderAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RiderAssignmentRepository extends JpaRepository<RiderAssignment, String> {
    long countByRiderIdAndActiveTrue(String riderId);
    Optional<RiderAssignment> findByOrderId(String orderId);
}
