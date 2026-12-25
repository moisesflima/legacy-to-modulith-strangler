#!/bin/bash
# Cleanup script for Legacy to Modulith Strangler Fig demo
# Safely removes only the demo resources

set -e

echo "=========================================="
echo "Cleaning up Legacy to Modulith Strangler Fig Demo"
echo "=========================================="

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

print_warning() {
    echo -e "${YELLOW}⚠ $1${NC}"
}

print_success() {
    echo -e "${GREEN}✓ $1${NC}"
}

print_error() {
    echo -e "${RED}✗ $1${NC}"
}

# Confirm before cleanup
print_warning "This will stop and remove all containers, networks, and volumes for the strangler-fig demo."
print_warning "Only the 'strangler-fig-network' and volumes 'legacy_postgres_data', 'modern_postgres_data' will be removed."
read -p "Are you sure you want to continue? (y/N) " -n 1 -r
echo

if [[ ! $REPLY =~ ^[Yy]$ ]]; then
    echo "Cleanup cancelled."
    exit 0
fi

# Stop and remove containers
echo "Stopping containers..."
docker-compose down

# Remove volumes
echo "Removing volumes..."
docker volume rm legacy-to-modulith-strangler_legacy_postgres_data 2>/dev/null || true
docker volume rm legacy-to-modulith-strangler_modern_postgres_data 2>/dev/null || true

# Remove network
echo "Removing network..."
docker network rm strangler-fig-network 2>/dev/null || true

# Remove built images (optional)
read -p "Remove built Docker images? (y/N) " -n 1 -r
echo
if [[ $REPLY =~ ^[Yy]$ ]]; then
    echo "Removing images..."
    docker rmi legacy-to-modulith-strangler-legacy-app 2>/dev/null || true
    docker rmi legacy-to-modulith-strangler-modern-app 2>/dev/null || true
fi

print_success "Cleanup complete!"
echo "Note: Maven build artifacts in target/ directories were not removed."
echo "Run 'mvn clean' in each module if you want to remove those as well."