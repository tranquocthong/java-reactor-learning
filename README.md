# Java Reactor Learning

This repository contains multiple Spring Boot examples demonstrating reactive programming with Project Reactor and R2DBC.

## Shared Database Setup

All examples in this repository share a single PostgreSQL instance running on port 5432. Each example uses its own database name for isolation.

### Automated Database Setup (Recommended)

Each example contains its own `setup-db.sh` script that automatically configures the database:

```bash
# Setup database for transactional-operator example
cd transactional-operator
./setup-db.sh

# Setup database for other examples
cd other-example
./setup-db.sh
```

### Manual Database Setup

If you prefer manual setup:

```bash
# Start PostgreSQL
docker-compose up -d

# Check logs
docker-compose logs postgres

# Stop PostgreSQL
docker-compose down
```

### Database Connection Details

- **Host**: localhost
- **Port**: 5432
- **Username**: postgres
- **Password**: password
- **Database**: Each example creates its own database

## Examples

### transactional-operator
Demonstrates TransactionalOperator usage in Spring R2DBC for handling complex reactive transactions.

**Database**: `transactional_db`

```bash
# Setup database (automatic detection from application.properties)
cd transactional-operator
./setup-db.sh

# Run the application
./gradlew bootRun
```

### template
Basic Spring Boot template with reactive web support.

**Database**: None (basic template, optional database support)

```bash
# Check database requirements (optional)
cd template
./setup-db.sh

# Run the application
./gradlew bootRun
```

## Adding New Examples

When adding new examples:

1. Create a new directory for your example
2. Configure your application.properties with a unique database name:
   ```properties
   spring.r2dbc.url=r2dbc:postgresql://localhost:5432/your_db_name
   spring.sql.init.mode=always
   spring.sql.init.schema-locations=classpath:schema.sql
   ```
3. Add schema initialization in `src/main/resources/schema.sql`
4. Copy and customize the setup script:
   ```bash
   # For database examples:
   cp transactional-operator/setup-db.sh your-project-directory/

   # For basic template examples:
   cp template/setup-db.sh your-project-directory/
   # Edit the PROJECT_NAME variable in the script if needed
   ```
5. Update this README with your new example

## Requirements

- Java 17+
- Docker and Docker Compose
- Gradle 8.5+
