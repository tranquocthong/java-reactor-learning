package com.example.jreactortemplate.repository;

import com.example.jreactortemplate.entity.User;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

@Repository
public interface UserRepository extends R2dbcRepository<User, Long> {

    Mono<User> findByUsername(String username);

    Mono<User> findByEmail(String email);

    Flux<User> findByBalanceGreaterThanEqual(BigDecimal balance);

    @Query("UPDATE users SET balance = balance + :amount, updated_at = CURRENT_TIMESTAMP WHERE id = :userId RETURNING *")
    Mono<User> updateBalance(Long userId, BigDecimal amount);

    @Query("SELECT COUNT(*) FROM users")
    Mono<Long> countAll();
}
