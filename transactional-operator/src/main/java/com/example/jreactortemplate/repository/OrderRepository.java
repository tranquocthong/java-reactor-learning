package com.example.jreactortemplate.repository;

import com.example.jreactortemplate.entity.Order;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

@Repository
public interface OrderRepository extends R2dbcRepository<Order, Long> {

    Flux<Order> findByUserId(Long userId);

    Flux<Order> findByStatus(String status);

    @Query("UPDATE orders SET status = :status, updated_at = CURRENT_TIMESTAMP WHERE id = :orderId RETURNING *")
    Mono<Order> updateStatus(Long orderId, String status);

    @Query("SELECT SUM(amount) FROM orders WHERE user_id = :userId AND status = 'COMPLETED'")
    Mono<BigDecimal> getTotalSpentByUser(Long userId);

    @Query("SELECT COUNT(*) FROM orders WHERE status = :status")
    Mono<Long> countByStatus(String status);
}
