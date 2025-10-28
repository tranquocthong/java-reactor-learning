package com.example.jreactortemplate;

import com.example.jreactortemplate.entity.Order;
import com.example.jreactortemplate.entity.User;
import com.example.jreactortemplate.service.TransactionalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/transactional")
public class TransactionalController {

    private final TransactionalService transactionalService;

    public TransactionalController(TransactionalService transactionalService) {
        this.transactionalService = transactionalService;
    }

    /**
     * Process a single order with multi-step nested pipeline transaction
     * POST /api/transactional/orders
     * Body: {"username": "alice", "productName": "Laptop", "amount": 500.00}
     */
    @PostMapping("/orders")
    public Mono<ResponseEntity<Order>> processOrder(@RequestBody Map<String, Object> orderRequest) {
        String username = (String) orderRequest.get("username");
        String productName = (String) orderRequest.get("productName");
        BigDecimal amount = new BigDecimal(orderRequest.get("amount").toString());

        return transactionalService.processOrderWithNestedPipeline(username, productName, amount)
                .map(order -> ResponseEntity.ok(order))
                .onErrorResume(error -> Mono.just(
                        ResponseEntity.badRequest().body(null)
                ));
    }

    /**
     * Transfer money between users with nested transaction
     * POST /api/transactional/transfer
     * Body: {"fromUsername": "alice", "toUsername": "bob", "amount": 100.00}
     */
    @PostMapping("/transfer")
    public Mono<ResponseEntity<String>> transferMoney(@RequestBody Map<String, Object> transferRequest) {
        String fromUsername = (String) transferRequest.get("fromUsername");
        String toUsername = (String) transferRequest.get("toUsername");
        BigDecimal amount = new BigDecimal(transferRequest.get("amount").toString());

        return transactionalService.transferMoney(fromUsername, toUsername, amount)
                .then(Mono.just(ResponseEntity.ok("Transfer completed successfully")))
                .onErrorResume(error -> Mono.just(
                        ResponseEntity.badRequest().body("Transfer failed: " + error.getMessage())
                ));
    }

    /**
     * Register multiple users with validation and audit logging
     * POST /api/transactional/users/bulk
     * Body: [{"username": "user1", "email": "user1@example.com"}, {"username": "user2", "email": "user2@example.com"}]
     */
    @PostMapping("/users/bulk")
    public Mono<ResponseEntity<List<User>>> registerUsersBulk(@RequestBody List<Map<String, String>> usersData) {
        return transactionalService.registerUsersWithValidation(Flux.fromIterable(usersData))
                .collectList()
                .map(users -> ResponseEntity.ok(users))
                .onErrorResume(error -> Mono.just(
                        ResponseEntity.badRequest().body(null)
                ));
    }

    /**
     * Process bulk orders for a user with budget validation
     * POST /api/transactional/orders/bulk/{username}
     * Body: [{"productName": "Book", "amount": 50.00}, {"productName": "Phone", "amount": 300.00}]
     */
    @PostMapping("/orders/bulk/{username}")
    public Mono<ResponseEntity<Map<String, Object>>> processBulkOrders(
            @PathVariable String username,
            @RequestBody List<Map<String, Object>> ordersData) {

        return transactionalService.processBulkOrders(username, Flux.fromIterable(ordersData))
                .map(result -> ResponseEntity.ok(result))
                .onErrorResume(error -> Mono.just(
                        ResponseEntity.badRequest().body(Map.of("error", error.getMessage()))
                ));
    }

    /**
     * Get user information (read-only operation)
     * GET /api/transactional/users/{username}
     */
    @GetMapping("/users/{username}")
    public Mono<ResponseEntity<User>> getUser(@PathVariable String username) {
        return transactionalService.getUserByUsername(username)
                .map(user -> ResponseEntity.ok(user))
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    /**
     * Get user's orders (read-only operation)
     * GET /api/transactional/users/{username}/orders
     */
    @GetMapping("/users/{username}/orders")
    public Mono<ResponseEntity<Flux<Order>>> getUserOrders(@PathVariable String username) {
        return transactionalService.getUserOrders(username)
                .collectList()
                .map(orders -> ResponseEntity.ok(Flux.fromIterable(orders)))
                .defaultIfEmpty(ResponseEntity.ok(Flux.empty()));
    }

    /**
     * Get user's total spending (read-only operation)
     * GET /api/transactional/users/{username}/total-spent
     */
    @GetMapping("/users/{username}/total-spent")
    public Mono<ResponseEntity<BigDecimal>> getUserTotalSpent(@PathVariable String username) {
        return transactionalService.getUserTotalSpent(username)
                .map(total -> ResponseEntity.ok(total))
                .defaultIfEmpty(ResponseEntity.ok(BigDecimal.ZERO));
    }

    /**
     * Health check endpoint to verify database connectivity
     * GET /api/transactional/health
     */
    @GetMapping("/health")
    public Mono<ResponseEntity<String>> health() {
        return Mono.just(ResponseEntity.ok("TransactionalOperator Demo Service is running"));
    }

    /**
     * Reset database to initial state (used by Gradle task only)
     * POST /api/transactional/reset-db
     */
    @PostMapping("/reset-db")
    public Mono<ResponseEntity<String>> resetDatabase() {
        return transactionalService.resetDatabaseToInitialState()
                .then(Mono.just(ResponseEntity.ok("Database reset to initial state successfully")))
                .onErrorResume(error -> Mono.just(
                        ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body("Failed to reset database: " + error.getMessage())
                ));
    }


    /**
     * Exception handler for better error responses
     */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleRuntimeException(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body("Error: " + ex.getMessage());
    }
}
