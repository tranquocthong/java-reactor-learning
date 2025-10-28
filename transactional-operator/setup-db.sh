#!/bin/bash

# Setup database for transactional-operator example
# This script automatically detects database configuration from application.properties

set -e

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_NAME="transactional-operator"

echo "Setting up database for $PROJECT_NAME..."

# Parse database name from application.properties
APP_PROPS="$PROJECT_DIR/src/main/resources/application.properties"
if [ ! -f "$APP_PROPS" ]; then
    echo "❌ Error: application.properties not found at $APP_PROPS"
    exit 1
fi

# Extract database name from R2DBC URL
DB_NAME=$(grep "spring.r2dbc.url" "$APP_PROPS" | sed 's/.*\/\([^\/]*\)$/\1/')
if [ -z "$DB_NAME" ]; then
    echo "❌ Error: Could not parse database name from application.properties"
    exit 1
fi

echo "Database name: $DB_NAME"

# Create .env file in project root (parent directory)
ENV_FILE="$PROJECT_DIR/../.env"
cat > "$ENV_FILE" << EOF
POSTGRES_DB=$DB_NAME
PROJECT_DIR=$PROJECT_NAME
EOF
echo ".env file created/updated at $ENV_FILE"

# Stop existing containers
echo "Stopping existing containers..."
cd "$PROJECT_DIR/.."
docker-compose down

# Start fresh database
echo "Starting database with configuration..."
docker-compose up -d postgres

# Wait for database to be ready
echo "Waiting for database to be ready..."
sleep 10

# Verify database creation
echo "Verifying database setup..."
docker exec java-reactor-postgres psql -U postgres -l | grep "$DB_NAME"

if [ $? -eq 0 ]; then
    echo "✅ Database '$DB_NAME' created successfully!"
    echo ""
    echo "To run the application:"
    echo "  cd $PROJECT_NAME"
    echo "  ./gradlew bootRun"
else
    echo "❌ Database creation failed!"
    exit 1
fi
