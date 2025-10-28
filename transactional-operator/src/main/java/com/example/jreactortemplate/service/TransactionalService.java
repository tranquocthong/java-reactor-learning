package com.example.jreactortemplate.service;

import com.example.jreactortemplate.entity.AuditLog;
import com.example.jreactortemplate.entity.Order;
import com.example.jreactortemplate.entity.User;
import com.example.jreactortemplate.repository.AuditLogRepository;
import com.example.jreactortemplate.repository.OrderRepository;
import com.example.jreactortemplate.repository.UserRepository;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.ReactiveTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Service
public class TransactionalService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final AuditLogRepository auditLogRepository;
    private final DatabaseClient databaseClient;
    private final TransactionalOperator transactionalOperator;

    public TransactionalService(
            UserRepository userRepository,
            OrderRepository orderRepository,
            AuditLogRepository auditLogRepository,
            DatabaseClient databaseClient,
            ReactiveTransactionManager transactionManager) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.auditLogRepository = auditLogRepository;
        this.databaseClient = databaseClient;
        this.transactionalOperator = TransactionalOperator.create(transactionManager);
    }

    /**
     * Complex multi-step nested pipeline transaction demonstrating TransactionalOperator
     * This simulates a complete e-commerce order processing workflow:
     * 1. Validate user balance
     * 2. Create order
     * 3. Deduct balance
     * 4. Update order status
     * 5. Log audit trail
     */
    public Mono<Order> processOrderWithNestedPipeline(String username, String productName, BigDecimal amount) {
        return transactionalOperator.execute(status -> {
            return userRepository.findByUsername(username)
                    .switchIfEmpty(Mono.error(new RuntimeException("User not found: " + username)))
                    .flatMap(user -> validateAndProcessOrder(user, productName, amount))
                    .flatMap(order -> createAuditLog("ORDER_CREATED", "ORDER", order.getId(),
                            String.format("Order created for user %s, product: %s, amount: %s",
                                    username, productName, amount))
                            .map(auditLog -> order));
        }).single();
    }

    /**
     * Nested pipeline within the transaction - validates balance and processes the order
     */
    private Mono<Order> validateAndProcessOrder(User user, String productName, BigDecimal amount) {
        // Step 1: Validate balance
        if (user.getBalance().compareTo(amount) < 0) {
            return Mono.error(new RuntimeException("Insufficient balance. Required: " + amount + ", Available: " + user.getBalance()));
        }

        // Step 2: Create order
        Order order = new Order(user.getId(), productName, amount);

        return orderRepository.save(order)
                .flatMap(savedOrder -> {
                    // Step 3: Deduct balance (nested operation)
                    return deductBalance(user.getId(), amount.negate())
                            .flatMap(updatedUser -> {
                                // Step 4: Update order status to COMPLETED (nested operation)
                                return updateOrderStatus(savedOrder.getId(), "COMPLETED")
                                        .flatMap(completedOrder -> {
                                            // Step 5: Log balance deduction
                                            return createAuditLog("BALANCE_DEDUCTED", "USER", user.getId(),
                                                    String.format("Balance deducted: %s, new balance: %s",
                                                            amount, updatedUser.getBalance()))
                                                    .map(auditLog -> completedOrder);
                                        });
                            });
                });
    }

    /**
     * Transfer money between users with nested validation and audit logging
     */
    public Mono<Void> transferMoney(String fromUsername, String toUsername, BigDecimal amount) {
        return transactionalOperator.execute(status -> {
            return userRepository.findByUsername(fromUsername)
                    .switchIfEmpty(Mono.error(new RuntimeException("Sender not found: " + fromUsername)))
                    .zipWith(userRepository.findByUsername(toUsername)
                            .switchIfEmpty(Mono.error(new RuntimeException("Receiver not found: " + toUsername))))
                    .flatMap(tuple -> {
                        User fromUser = tuple.getT1();
                        User toUser = tuple.getT2();

                        // Validate sender has sufficient balance
                        if (fromUser.getBalance().compareTo(amount) < 0) {
                            return Mono.error(new RuntimeException("Insufficient balance for transfer"));
                        }

                        // Perform nested transfer operations
                        return deductBalance(fromUser.getId(), amount.negate())
                                .flatMap(sender -> addBalance(toUser.getId(), amount))
                                .flatMap(receiver -> {
                                    // Create audit logs for both operations
                                    return createAuditLog("MONEY_TRANSFER_SENT", "USER", fromUser.getId(),
                                            String.format("Transferred %s to %s", amount, toUsername))
                                            .flatMap(sentLog -> createAuditLog("MONEY_TRANSFER_RECEIVED", "USER", toUser.getId(),
                                                    String.format("Received %s from %s", amount, fromUsername)))
                                            .then();
                                });
                    });
        }).then();
    }

    /**
     * Bulk user registration with nested validation and rollback capability
     */
    public Flux<User> registerUsersWithValidation(Flux<Map<String, String>> userData) {
        return transactionalOperator.execute(status ->
            userData.flatMap(data -> {
                String username = data.get("username");
                String email = data.get("email");

                // Validate input
                if (username == null || email == null) {
                    return Mono.error(new RuntimeException("Username and email are required"));
                }

                User user = new User(username, email, BigDecimal.ZERO);

                // Check for existing user (nested validation)
                return userRepository.findByUsername(username)
                        .flatMap(existing -> Mono.error(new RuntimeException("Username already exists: " + username)))
                        .cast(User.class)
                        .switchIfEmpty(userRepository.findByEmail(email)
                                .flatMap(existing -> Mono.error(new RuntimeException("Email already exists: " + email)))
                                .cast(User.class)
                                .switchIfEmpty(userRepository.save(user)))
                        .flatMap(savedUser -> createAuditLog("USER_REGISTERED", "USER", savedUser.getId(),
                                String.format("User registered: %s (%s)", username, email))
                                .map(auditLog -> savedUser));
            })
        );
    }

    /**
     * Complex nested pipeline: Process multiple orders for a user with budget validation
     */
    public Mono<Map<String, Object>> processBulkOrders(String username, Flux<Map<String, Object>> ordersData) {
        return transactionalOperator.execute(status -> {
            return userRepository.findByUsername(username)
                    .switchIfEmpty(Mono.error(new RuntimeException("User not found: " + username)))
                    .flatMap(user -> {
                        // Calculate total order amount
                        return ordersData.collectList()
                                .flatMap(orderList -> {
                                    BigDecimal totalAmount = orderList.stream()
                                            .map(order -> (BigDecimal) order.get("amount"))
                                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                                    // Validate total budget
                                    if (user.getBalance().compareTo(totalAmount) < 0) {
                                        return Mono.error(new RuntimeException("Insufficient balance for bulk orders"));
                                    }

                                    // Process orders sequentially with nested operations
                                    return Flux.fromIterable(orderList)
                                            .flatMap(orderData -> {
                                                String productName = (String) orderData.get("productName");
                                                BigDecimal amount = (BigDecimal) orderData.get("amount");

                                                return processOrderWithNestedPipeline(username, productName, amount);
                                            })
                                            .collectList()
                                            .flatMap(processedOrders -> {
                                                // Get final user balance
                                                return userRepository.findByUsername(username)
                                                        .map(finalUser -> Map.<String, Object>of(
                                                                "user", finalUser,
                                                                "processedOrders", processedOrders,
                                                                "totalAmount", totalAmount
                                                        ));
                                            });
                                });
                    });
        }).single();
    }

    // Helper methods for common operations

    private Mono<User> deductBalance(Long userId, BigDecimal amount) {
        return userRepository.updateBalance(userId, amount);
    }

    private Mono<User> addBalance(Long userId, BigDecimal amount) {
        return userRepository.updateBalance(userId, amount);
    }

    private Mono<Order> updateOrderStatus(Long orderId, String status) {
        return orderRepository.updateStatus(orderId, status);
    }

    private Mono<AuditLog> createAuditLog(String operationType, String entityType, Long entityId, String details) {
        AuditLog auditLog = new AuditLog(operationType, entityType, entityId, details);
        return auditLogRepository.save(auditLog);
    }

    // Read-only operations (no transaction needed)

    public Mono<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public Flux<Order> getUserOrders(String username) {
        return userRepository.findByUsername(username)
                .flatMapMany(user -> orderRepository.findByUserId(user.getId()));
    }

    public Mono<BigDecimal> getUserTotalSpent(String username) {
        return userRepository.findByUsername(username)
                .flatMap(user -> orderRepository.getTotalSpentByUser(user.getId()))
                .defaultIfEmpty(BigDecimal.ZERO);
    }


    /**
     * Reset database sequences to start from 1
     */
    private Mono<Void> resetSequences() {
        return databaseClient.sql("ALTER SEQUENCE users_id_seq RESTART WITH 1")
                .then()
                .then(databaseClient.sql("ALTER SEQUENCE orders_id_seq RESTART WITH 1").then())
                .then(databaseClient.sql("ALTER SEQUENCE audit_log_id_seq RESTART WITH 1").then())
                .then();
    }

    /**
     * Clear all data and reset database to initial state with sample data
     * This method is used by Gradle task only
     */
    public Mono<Void> resetDatabaseToInitialState() {
        return transactionalOperator.execute(status -> {
            // Delete in correct order due to foreign key constraints
            return auditLogRepository.deleteAll()
                    .then(orderRepository.deleteAll())
                    .then(userRepository.deleteAll())
                    .then(resetSequences())
                    .then(insertInitialData());
        }).then();
    }

    /**
     * Insert initial sample data
     */
    private Mono<Void> insertInitialData() {
        return databaseClient.sql("INSERT INTO users (username, email, balance) VALUES " +
                        "('alice', 'alice@example.com', 1000.00), " +
                        "('bob', 'bob@example.com', 500.00), " +
                        "('charlie', 'charlie@example.com', 750.00) " +
                        "ON CONFLICT (username) DO NOTHING")
                .then()
                .then();
    }
}
