package com.example.jreactortemplate.repository;

import com.example.jreactortemplate.entity.AuditLog;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface AuditLogRepository extends R2dbcRepository<AuditLog, Long> {

    Flux<AuditLog> findByEntityTypeAndEntityId(String entityType, Long entityId);

    Flux<AuditLog> findByOperationType(String operationType);

    Mono<Long> countByOperationType(String operationType);
}
