# TransactionalOperator Demo - Spring R2DBC

TransactionalOperator là cơ chế trong Spring R2DBC (Reactive stack) dùng để xử lý giao dịch (transaction) trong môi trường reactive non-blocking, thay thế cho annotation truyền thống @Transactional của Spring Data JDBC/JPA.

## Tổng quan

Dự án này minh họa cách sử dụng TransactionalOperator trong Spring R2DBC để thực hiện các hoạt động database phức tạp với multi-step nested pipeline trong môi trường reactive.

## Tính năng chính

- **R2DBC Integration**: Sử dụng Spring Data R2DBC với PostgreSQL
- **TransactionalOperator**: Quản lý giao dịch reactive
- **Multi-step Nested Pipeline**: Xử lý các hoạt động phức tạp theo pipeline
- **Docker Compose**: Cấu hình database PostgreSQL với Docker
- **RESTful API**: Các endpoint để test các tính năng transactional

## Kiến trúc

```
├── config/
│   └── DatabaseConfig.java          # Cấu hình R2DBC và TransactionManager
├── entity/
│   ├── User.java                    # Entity người dùng
│   ├── Order.java                   # Entity đơn hàng
│   └── AuditLog.java                # Entity audit log
├── repository/
│   ├── UserRepository.java          # Repository cho User
│   ├── OrderRepository.java         # Repository cho Order
│   └── AuditLogRepository.java      # Repository cho AuditLog
├── service/
│   └── TransactionalService.java    # Service với TransactionalOperator
└── TransactionalController.java     # REST controller
```

## Cài đặt và Chạy

### Yêu cầu hệ thống

- Java 17+
- Docker và Docker Compose
- Gradle 8.5+

### Khởi động Database

```bash
# Chạy PostgreSQL với Docker Compose (từ thư mục root)
cd ../..  # Về thư mục root của project
docker-compose up -d

# Kiểm tra database đã sẵn sàng
docker-compose logs postgres
```

### Chạy ứng dụng

```bash
# Build và chạy ứng dụng
./gradlew bootRun

# Hoặc build JAR và chạy
./gradlew build
java -jar build/libs/transactional-operator-0.0.1-SNAPSHOT.jar
```

Ứng dụng sẽ chạy trên `http://localhost:8080`

### Gradle Tasks for Database Operations

```bash
# Chạy ứng dụng với thông tin database operations
./gradlew runWithDb

# Reset database về trạng thái ban đầu với dữ liệu mẫu
./gradlew clearDb
```

## API Endpoints

### Transactional Operations

#### 1. Xử lý đơn hàng (Multi-step Pipeline)
```bash
POST /api/transactional/orders
Content-Type: application/json

{
  "username": "alice",
  "productName": "Laptop",
  "amount": 500.00
}
```

**Quy trình:**
1. Validate số dư người dùng
2. Tạo đơn hàng
3. Trừ tiền từ tài khoản
4. Cập nhật trạng thái đơn hàng
5. Ghi audit log

#### 2. Chuyển tiền giữa người dùng
```bash
POST /api/transactional/transfer
Content-Type: application/json

{
  "fromUsername": "alice",
  "toUsername": "bob",
  "amount": 100.00
}
```

#### 3. Đăng ký nhiều người dùng (Bulk Registration)
```bash
POST /api/transactional/users/bulk
Content-Type: application/json

[
  {"username": "user1", "email": "user1@example.com"},
  {"username": "user2", "email": "user2@example.com"}
]
```

#### 4. Xử lý nhiều đơn hàng (Bulk Orders)
```bash
POST /api/transactional/orders/bulk/{username}
Content-Type: application/json

[
  {"productName": "Book", "amount": 50.00},
  {"productName": "Phone", "amount": 300.00}
]
```

### Read Operations (Non-transactional)

#### 5. Lấy thông tin người dùng
```bash
GET /api/transactional/users/{username}
```

#### 6. Lấy danh sách đơn hàng của người dùng
```bash
GET /api/transactional/users/{username}/orders
```

#### 7. Lấy tổng chi tiêu của người dùng
```bash
GET /api/transactional/users/{username}/total-spent
```

#### 8. Health Check
```bash
GET /api/transactional/health
```

### Database Management (Testing/Development)

#### Database Reset via Gradle
```bash
./gradlew clearDb
```
**Chức năng:** Reset database về trạng thái ban đầu với dữ liệu mẫu (Alice, Bob, Charlie)

## Ví dụ sử dụng

### 1. Xử lý đơn hàng thành công
```bash
curl -X POST http://localhost:8080/api/transactional/orders \
  -H "Content-Type: application/json" \
  -d '{"username": "alice", "productName": "Laptop", "amount": 500.00}'

# Response: Order object với status "COMPLETED"
```

### 2. Xử lý đơn hàng thất bại (không đủ số dư)
```bash
curl -X POST http://localhost:8080/api/transactional/orders \
  -H "Content-Type: application/json" \
  -d '{"username": "alice", "productName": "Expensive Item", "amount": 2000.00}'

# Response: Error message "Insufficient balance..."
```

### 3. Chuyển tiền
```bash
curl -X POST http://localhost:8080/api/transactional/transfer \
  -H "Content-Type: application/json" \
  -d '{"fromUsername": "alice", "toUsername": "bob", "amount": 100.00}'

# Response: "Transfer completed successfully"
```

## Cơ chế TransactionalOperator

TransactionalOperator cho phép:

- **Nested Transactions**: Các pipeline phức tạp với nhiều bước
- **Automatic Rollback**: Tự động rollback khi có lỗi
- **Reactive Streams**: Hoạt động với Flux/Mono
- **Resource Management**: Quản lý connection tự động

### Ví dụ Multi-step Pipeline:

```java
public Mono<Order> processOrderWithNestedPipeline(String username, String productName, BigDecimal amount) {
    return transactionalOperator.execute(status -> {
        return userRepository.findByUsername(username)
                .flatMap(user -> validateAndProcessOrder(user, productName, amount))
                .flatMap(order -> createAuditLog(...));
    });
}
```

## Testing với Postman

Collection Postman đầy đủ đã được tạo để test tất cả các API endpoints và workflows:

```bash
# Import file collection vào Postman
TransactionalOperator.postman_collection.json
```

**Collection bao gồm:**

### 📋 Individual API Tests
- Health Check endpoints
- User management operations
- Order processing (success/failure scenarios)
- Money transfer operations
- Bulk operations

### 🔄 Complete Transactional Flows
- **🏃 E-commerce Flow**: Đặt hàng → Kiểm tra số dư → Xác nhận đơn hàng
- **💸 Money Transfer Flow**: Chuyển tiền → Xác nhận số dư hai bên
- **📦 Bulk Operations Flow**: Đăng ký users → Đặt hàng số lượng lớn

### 🔧 Collection Variables
```javascript
baseUrl: http://localhost:8080/api
user_alice: alice
user_bob: bob
user_charlie: charlie
```

**Cách sử dụng:**
1. Import collection vào Postman
2. Set biến `baseUrl` theo port của ứng dụng (mặc định: 8080)
3. Chạy từng request hoặc chạy theo flow để test đầy đủ tính năng

## Dừng ứng dụng

```bash
# Dừng ứng dụng Spring Boot (Ctrl+C)

# Dừng database
docker-compose down
```

