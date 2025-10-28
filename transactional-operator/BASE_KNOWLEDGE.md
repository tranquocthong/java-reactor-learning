Kiến thức toàn diện về Quản lý Giao dịch Phản ứng (Reactive) với R2DBC

---

## ⚙️ 1. R2dbcTransactionManager

**R2dbcTransactionManager** là thành phần trung tâm trong Spring Framework để quản lý các giao dịch cơ sở dữ liệu khi sử dụng **R2DBC (Reactive Relational Database Connectivity)**.

### 🧩 Định nghĩa
Đây là một triển khai (implementation) của giao diện `ReactiveTransactionManager` của Spring. Vai trò chính của nó là điều phối các giao dịch trên một `ConnectionFactory` R2DBC duy nhất.

> Nó tương đương với `DataSourceTransactionManager` trong thế giới đồng bộ (blocking) của JDBC.

### ⚙️ Cơ chế hoạt động: Từ ThreadLocal đến Context

#### 🧵 Vấn đề trong lập trình đồng bộ (Blocking)
Trong JDBC truyền thống, Spring sử dụng `ThreadLocal` để lưu trữ kết nối (connection) cơ sở dữ liệu. Khi một giao dịch bắt đầu, kết nối được lấy từ pool và gắn vào `ThreadLocal` của luồng (thread) đang thực thi. Bất kỳ phương thức nào được gọi trong cùng một luồng đều có thể truy cập cùng một kết nối đó, đảm bảo tính nhất quán của giao dịch.

#### 🔄 Thách thức trong lập trình phản ứng (Reactive)
Trong môi trường phản ứng (như Project Reactor/WebFlux), công việc không bị ràng buộc vào một luồng cụ thể. Một chuỗi (stream) xử lý có thể bắt đầu ở một luồng, tiếp tục ở một luồng khác (ví dụ: sau một I/O không chặn). Do đó, mô hình ThreadLocal hoàn toàn thất bại.

#### ✅ Giải pháp của R2DBC
`R2dbcTransactionManager` giải quyết vấn đề này bằng cách sử dụng **Reactor Context**:

- Khi một giao dịch bắt đầu (ví dụ: thông qua `TransactionalOperator`), trình quản lý sẽ lấy một Connection từ `ConnectionFactory`.
- Nó **không lưu Connection này vào ThreadLocal**, mà đặt vào **Context** của Subscriber.
- Context này được truyền theo chiều dọc (downstream) qua toàn bộ chuỗi reactive (`Mono` hoặc `Flux`).
- Mọi thao tác cơ sở dữ liệu bên trong chuỗi này đều có thể truy cập Connection từ Context, đảm bảo tất cả chạy trong cùng giao dịch.

### ⚙️ Cấu hình cơ bản (Spring Boot)

Spring Boot thường tự động cấu hình `R2dbcTransactionManager` nếu phát hiện `ConnectionFactory` và `Spring Data R2DBC` trên classpath.

Tuy nhiên, nếu cần cấu hình thủ công:

```java
@Configuration
public class DatabaseConfig {

    @Bean
    public R2dbcTransactionManager transactionManager(ConnectionFactory connectionFactory) {
        return new R2dbcTransactionManager(connectionFactory);
    }
}
```

---

## 🔏 2. TransactionalOperator

`TransactionalOperator` là tiện ích cho phép bạn định nghĩa ranh giới giao dịch **một cách tường minh (programmatic)** trong reactive chain.

### ❓ Tại sao cần TransactionalOperator?

Annotation `@Transactional` truyền thống dựa trên AOP và `ThreadLocal`. Như đã giải thích, điều này **không hoạt động tốt trong reactive**.

Dù Spring hỗ trợ `@Transactional` cho `Mono`/`Flux`, nhưng dễ lỗi — giao dịch có thể kết thúc trước khi stream thực sự chạy (do deferred subscription).

`TransactionalOperator` cung cấp cách tiếp cận **an toàn và rõ ràng hơn**, bằng cách **bọc logic nghiệp vụ bên trong Reactor Context**.

### 💡 Cách sử dụng

```java
@Service
public class MyUserService {

    private final UserRepository userRepository;
    private final AuditService auditService;
    private final TransactionalOperator transactionalOperator;

    public MyUserService(UserRepository userRepository,
                         AuditService auditService,
                         ReactiveTransactionManager transactionManager) {
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.transactionalOperator = TransactionalOperator.create(transactionManager);
    }

    public Mono<User> createUser(User user) {

        Mono<User> saveUserLogic = userRepository.save(user)
            .doOnNext(savedUser -> System.out.println("Đã lưu người dùng: " + savedUser.getId()));

        Mono<Void> saveAuditLogic = auditService.log("Tạo người dùng mới: " + user.getUsername());

        Mono<User> combinedLogic = saveUserLogic.flatMap(savedUser -> saveAuditLogic.thenReturn(savedUser));

        return combinedLogic.as(transactionalOperator::transactional);
    }

    public Mono<Void> deleteUser(Long userId) {

        Mono<Void> deleteLogic = userRepository.deleteById(userId)
            .then(auditService.log("Đã xóa người dùng: " + userId));

        return transactionalOperator.transactional(deleteLogic);
    }
}
```

---

## 🛡️ 3. Mức độ Cô lập Giao dịch (Transactional Isolation Level)

Mức độ cô lập xác định mức độ mà một giao dịch tách biệt khỏi các thay đổi dữ liệu của giao dịch khác.

### ⚠️ Các vấn đề tương tranh

| Vấn đề | Mô tả |
|--------|-------|
| Dirty Read | Đọc dữ liệu chưa commit từ giao dịch khác |
| Non-Repeatable Read | Đọc cùng một row hai lần, nhưng giá trị thay đổi |
| Phantom Read | Số lượng row trong truy vấn thay đổi giữa các lần đọc |

### 🧱 Các mức độ cô lập (SQL Standard)

| Mức độ | Dirty Read | Non-Repeatable Read | Phantom Read | Mô tả |
|--------|-------------|---------------------|---------------|--------|
| READ_UNCOMMITTED | ⚠️ Cho phép | ⚠️ Cho phép | ⚠️ Cho phép | Mức thấp nhất, gần như không cô lập |
| READ_COMMITTED | ❌ Ngăn chặn | ⚠️ Cho phép | ⚠️ Cho phép | Chỉ đọc dữ liệu đã commit |
| REPEATABLE_READ | ❌ Ngăn chặn | ❌ Ngăn chặn | ⚠️ Cho phép | Đảm bảo đọc lại cùng row không thay đổi |
| SERIALIZABLE | ❌ Ngăn chặn | ❌ Ngăn chặn | ❌ Ngăn chặn | Mức cao nhất, đảm bảo toàn vẹn nhưng giảm hiệu năng |

### ⚙️ Thiết lập trong R2DBC

#### 1️⃣ Cấu hình mặc định trên R2dbcTransactionManager

```java
@Bean
public R2dbcTransactionManager transactionManager(ConnectionFactory connectionFactory) {
    R2dbcTransactionManager txManager = new R2dbcTransactionManager(connectionFactory);

    txManager.setTransactionDefinition(
        new DefaultTransactionDefinition(TransactionDefinition.ISOLATION_REPEATABLE_READ)
    );

    return txManager;
}
```

#### 2️⃣ Cấu hình riêng từng giao dịch với TransactionalOperator

```java
public class MyService {

    private final TransactionalOperator readCommittedOperator;
    private final TransactionalOperator serializableOperator;

    public MyService(ReactiveTransactionManager transactionManager) {
        this.readCommittedOperator = TransactionalOperator.create(transactionManager);

        DefaultTransactionDefinition serializableDefinition = new DefaultTransactionDefinition();
        serializableDefinition.setIsolationLevel(TransactionDefinition.ISOLATION_SERIALIZABLE);

        this.serializableOperator = TransactionalOperator.create(transactionManager, serializableDefinition);
    }

    public Mono<Void> normalUpdate(Data data) {
        return doUpdate(data).as(readCommittedOperator::transactional);
    }

    public Mono<Void> criticalUpdate(Data data) {
        return doCriticalUpdate(data).as(serializableOperator::transactional);
    }
}
```

---
**📘 Tổng kết:**  
- Dùng `R2dbcTransactionManager` để quản lý transaction reactive.  
- Dùng `TransactionalOperator` để tạo phạm vi giao dịch an toàn trong `Mono`/`Flux`.  
- Thiết lập Isolation Level cẩn thận theo yêu cầu nghiệp vụ.
