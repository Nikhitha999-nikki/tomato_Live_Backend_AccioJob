package com.tomatolive.repository;

import com.tomatolive.domain.OrderIdempotency;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderIdempotencyRepository extends JpaRepository<OrderIdempotency, String> {
}
