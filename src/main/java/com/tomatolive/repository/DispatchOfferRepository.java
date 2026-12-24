package com.tomatolive.repository;

import com.tomatolive.domain.DispatchOffer;
import com.tomatolive.domain.OfferStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DispatchOfferRepository extends JpaRepository<DispatchOffer, String> {
    List<DispatchOffer> findByOrderIdAndStatus(String orderId, OfferStatus status);
    List<DispatchOffer> findByRiderIdAndStatus(String riderId, OfferStatus status);
    Optional<DispatchOffer> findByOrderIdAndRiderId(String orderId, String riderId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from DispatchOffer o where o.id = :id")
    Optional<DispatchOffer> findByIdForUpdate(@Param("id") String id);
}
