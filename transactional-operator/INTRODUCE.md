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

2. Run with Gradle:
   ```bash
   # On Unix/Mac:
   ./gradlew bootRun

   # On Windows:
   gradlew.bat bootRun
   ```

3. The application will start on `http://localhost:8080`

### Troubleshooting

#### Port Already in Use
If you see "Port 8080 was already in use", you can:

**Option 1: Use a different port**
```bash
# Run with a custom port
./gradlew bootRun --args='--server.port=8081'

# Or edit src/main/resources/application.properties
server.port=8081
```

**Option 2: Use a random available port**
```bash
./gradlew bootRun --args='--server.port=0'
```

**Option 3: Find and stop the process using port 8080**
```bash
# Check what's using port 8080
lsof -i :8080
# or
netstat -tulpn | grep :8080

# Kill the process (replace PID with actual process ID)
kill -9 <PID>
```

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
- Integrating with databases (R2DBC for reactive database access)
- Adding security with Spring Security reactive support
- Implementing reactive service layers
- Adding reactive repositories
