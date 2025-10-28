# Java Reactor Template

A template project for Spring Boot 3.1.x with Reactor (WebFlux) for reactive programming.

## Features

- Spring Boot 3.1.5
- WebFlux for reactive web development
- Reactor Core for reactive streams
- Hello World endpoints demonstrating reactive programming

## Project Structure

```
├── build.gradle                                    # Gradle build configuration
├── gradle/
│   └── wrapper/
│       ├── gradle-wrapper.jar                     # Gradle wrapper JAR
│       └── gradle-wrapper.properties             # Gradle wrapper properties
├── gradlew                                        # Unix/Mac Gradle wrapper script
├── gradlew.bat                                    # Windows Gradle wrapper script
└── src/
    ├── main/
    │   ├── java/com/example/jreactortemplate/
    │   │   ├── JavaReactorTemplateApplication.java  # Main application class
    │   │   └── HelloController.java                 # Hello World controller
    │   └── resources/
    │       └── application.properties               # Application configuration
    └── test/
        └── java/com/example/jreactortemplate/       # Test classes
```

## Getting Started

### Prerequisites

- Java 17 or higher
- Gradle 8.5+ (or use the included Gradle wrapper)

### Running the Application

1. Navigate to the template directory:
   ```bash
   cd template
   ```

2. Check database requirements (optional):
   ```bash
   ./setup-db.sh
   ```
   *Note: This template doesn't require a database by default*

3. Run with Gradle:
   ```bash
   # On Unix/Mac:
   ./gradlew bootRun

   # On Windows:
   gradlew.bat bootRun
   ```

4. The application will start on `http://localhost:8080`

### API Endpoints

- `GET /api/hello` - Returns a simple Hello World message
- `GET /api/hello-delayed` - Returns a Hello World message with 2-second delay (demonstrates reactive delay)

### Testing the Endpoints

```bash
# Simple hello
curl http://localhost:8080/api/hello

# Delayed hello (will take 2 seconds)
curl http://localhost:8080/api/hello-delayed
```

## Dependencies

- `spring-boot-starter-webflux` - Reactive web framework
- `reactor-core` - Reactive streams library (included with WebFlux)
- `spring-boot-starter-test` - Testing framework
- `reactor-test` - Testing utilities for Reactor

## Configuration

The application is configured in `src/main/resources/application.properties`:

- Server port: 8080
- Base path: `/api`
- Logging levels configured for reactive components

## Building

To build the project:

```bash
# On Unix/Mac:
./gradlew build

# On Windows:
gradlew.bat build
```

The JAR file will be created in `build/libs/` directory.

## Next Steps

This template provides a basic setup. You can extend it by:

- Adding more reactive controllers
- **Adding Database Support:**
  1. Add R2DBC dependencies to `build.gradle`
  2. Configure database connection in `application.properties`
  3. Add `schema.sql` for database initialization
  4. Run `./setup-db.sh` to setup database
- Adding security with Spring Security reactive support
- Implementing reactive service layers
- Adding reactive repositories

### Adding Database Support Example

To add PostgreSQL database support:

1. **Update build.gradle:**
   ```gradle
   dependencies {
       implementation 'org.springframework.boot:spring-boot-starter-webflux'
       implementation 'org.springframework.boot:spring-boot-starter-data-r2dbc'
       implementation 'org.postgresql:r2dbc-postgresql'
       // ... other dependencies
   }
   ```

2. **Update application.properties:**
   ```properties
   # Add database configuration
   spring.r2dbc.url=r2dbc:postgresql://localhost:5432/my_template_db
   spring.r2dbc.username=postgres
   spring.r2dbc.password=password
   spring.sql.init.mode=always
   spring.sql.init.schema-locations=classpath:schema.sql
   ```

3. **Create schema.sql:**
   ```sql
   -- Your database schema here
   CREATE TABLE IF NOT EXISTS example_table (
       id SERIAL PRIMARY KEY,
       name VARCHAR(100) NOT NULL
   );
   ```

4. **Run setup script:**
   ```bash
   ./setup-db.sh  # Will detect and setup database automatically
   ```
