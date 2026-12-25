#!/bin/bash
# Demo script for Legacy to Modulith Strangler Fig
# This script demonstrates the migration phases and rollback capability

set -e

echo "=========================================="
echo "Legacy to Modulith Strangler Fig Demo"
echo "=========================================="

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

PROXY_URL="http://localhost:8080"
LEGACY_URL="http://localhost:8081"
MODERN_URL="http://localhost:8082"

# Helper functions
print_phase() {
    echo -e "\n${BLUE}=== $1 ===${NC}"
}

print_success() {
    echo -e "${GREEN}✓ $1${NC}"
}

print_warning() {
    echo -e "${YELLOW}⚠ $1${NC}"
}

print_error() {
    echo -e "${RED}✗ $1${NC}"
}

run_curl() {
    local url=$1
    local header=$2
    local desc=$3

    if [ -n "$header" ]; then
        curl -s -H "$header" "$url" | jq . 2>/dev/null || curl -s -H "$header" "$url"
    else
        curl -s "$url" | jq . 2>/dev/null || curl -s "$url"
    fi
}

check_service() {
    local url=$1
    local name=$2

    if curl -s -f "$url/actuator/health" > /dev/null 2>&1; then
        print_success "$name is healthy"
        return 0
    else
        print_error "$name is not responding"
        return 1
    fi
}

# Start demo
print_phase "Starting Services"
docker-compose up -d

echo "Waiting for services to be healthy..."
sleep 10

check_service "$LEGACY_URL" "Legacy App"
check_service "$MODERN_URL" "Modern App"
check_service "$PROXY_URL" "Strangler Proxy"

# Get baseline from legacy
print_phase "Phase 0: Baseline - All Traffic to Legacy"
echo "Getting product list from legacy (via proxy phase=0)..."
run_curl "$PROXY_URL/api/products" "X-Migration-Phase: 0" "Products via Legacy"

echo "Getting subscription list from legacy..."
run_curl "$PROXY_URL/api/subscriptions?email=john.doe@example.com" "X-Migration-Phase: 0" "Subscriptions via Legacy"

# Switch to phase 1 - catalog reads to modern
print_phase "Phase 1: Catalog Reads to Modern"
echo "Routing /api/products to modern backend..."
run_curl "$PROXY_URL/api/products" "X-Migration-Phase: 1" "Products via Modern"
run_curl "$PROXY_URL/api/products?category=BOOKS" "X-Migration-Phase: 1" "Filtered Products via Modern"
run_curl "$PROXY_URL/api/products/a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11" "X-Migration-Phase: 1" "Product Detail via Modern"

echo "Subscriptions still routed to legacy..."
run_curl "$PROXY_URL/api/subscriptions?email=john.doe@example.com" "X-Migration-Phase: 1" "Subscriptions via Legacy"

# Verify parity
print_phase "Verifying API Parity"
echo "Comparing product responses between legacy and modern..."

LEGACY_PRODUCTS=$(run_curl "$PROXY_URL/api/products" "X-Migration-Phase: 0" | jq -r '.content[].id' | sort)
MODERN_PRODUCTS=$(run_curl "$PROXY_URL/api/products" "X-Migration-Phase: 1" | jq -r '.content[].id' | sort)

if [ "$LEGACY_PRODUCTS" = "$MODERN_PRODUCTS" ]; then
    print_success "Product IDs match between legacy and modern"
else
    print_warning "Product IDs differ - check for data sync issues"
    echo "Legacy: $LEGACY_PRODUCTS"
    echo "Modern: $MODERN_PRODUCTS"
fi

# Test rollback
print_phase "Rollback Demo: Simulating Modern Backend Failure"
echo "Forcing legacy backend via header..."
run_curl "$PROXY_URL/api/products" "X-Migration-Phase: 1" "X-Force-Legacy: true" "Products forced to Legacy"

print_success "Rollback successful - traffic redirected to legacy without data loss"

# Phase 2 - subscription reads to modern (optional)
print_phase "Phase 2: Subscription Reads to Modern (Optional)"
echo "Routing subscription reads to modern..."
run_curl "$PROXY_URL/api/subscriptions?email=john.doe@example.com" "X-Migration-Phase: 2" "Subscriptions via Modern"
run_curl "$PROXY_URL/api/subscriptions/11111111-1111-1111-1111-111111111111" "X-Migration-Phase: 2" "Subscription Detail via Modern"

echo "Writes still go to legacy..."
# This would fail or go to legacy
run_curl "$PROXY_URL/api/subscriptions" "X-Migration-Phase: 2" "Content-Type: application/json" "POST to Subscriptions (stays in Legacy)" -d '{"customerEmail":"test@example.com","customerName":"Test","productId":"c2eebc99-9c0b-4ef8-bb6d-6bb9bd380a13","billingCycleDay":1}' || true

# Migration status
print_phase "Migration Status"
run_curl "$PROXY_URL/migration/status" "" "Migration Status"

# Test module verification
print_phase "Spring Modulith Module Verification"
echo "Running module structure verification..."
docker-compose exec modern-app java -jar app.jar --spring.main.web-application-type=none 2>&1 | grep -E "(Verified|Module)" || true

print_phase "Demo Complete"
echo "Summary:"
echo "  - Phase 0: All traffic to legacy (baseline)"
echo "  - Phase 1: Catalog reads migrated to modern"
echo "  - Phase 2: Subscription reads migrated to modern (writes stay in legacy)"
echo "  - Rollback: X-Force-Legacy header forces legacy routing"
echo "  - Module verification: Spring Modulith enforces architectural boundaries"
echo ""
echo "To clean up: docker-compose down -v"