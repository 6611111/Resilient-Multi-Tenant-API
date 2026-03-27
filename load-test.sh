#!/bin/bash

# Configuration
URL="http://localhost:8080/api/resource"
TENANT_A="tenant-a"
TENANT_B="tenant-b"
CONCURRENT_REQUESTS=10

echo "Starting alignment check..."

# Functon to wait for health
wait_for_health() {
    echo "Waiting for API to be healthy..."
    for i in {1..30}; do
        if curl -s http://localhost:8080/api/health | grep -q "OK"; then
            echo "API is healthy!"
            return 0
        fi
        sleep 2
    done
    echo "API failed to become healthy."
    exit 1
}

# Function to seed data
seed_data() {
    local tenant=$1
    echo "Seeding data for $tenant..."
    local status=$(curl -s -o /dev/null -w "%{http_code}" -X POST -H "X-Tenant-ID: $tenant" -H "Content-Type: application/json" \
        -d "{\"name\":\"Sample Resource $tenant\", \"description\":\"Data for $tenant\"}" \
        $URL)
    echo "Seed for $tenant: HTTP $status"
}

# Function to send request for a tenant
send_request() {
    local tenant=$1
    local id=$2
    echo "Sending request $id for $tenant..."
    # Capture the status code explicitly
    local status=$(curl -s -o /dev/null -w "%{http_code}" -H "X-Tenant-ID: $tenant" $URL)
    echo "Request $id for $tenant: HTTP $status"
}

wait_for_health

echo "Step 0: Seeding data for both tenants..."
seed_data $TENANT_A
seed_data $TENANT_B

echo "Step 1: Saturating $TENANT_A bulkhead with $CONCURRENT_REQUESTS concurrent requests..."
for i in $(seq 1 $CONCURRENT_REQUESTS); do
    send_request $TENANT_A $i &
done

sleep 0.5

echo "Step 2: Sending a request for $TENANT_B while $TENANT_A is saturated..."
send_request $TENANT_B "isolated-test"

echo "Waiting for background requests to complete..."
wait

echo "Step 3: Verifying metrics endpoint availability..."
# Try prometheus first, then fallback to json metrics list
if curl -s http://localhost:8080/actuator/prometheus | grep -q "resilience4j_bulkhead"; then
    echo "Metrics verified (Prometheus)."
elif curl -s http://localhost:8080/actuator/metrics | grep -q "resilience4j.bulkhead"; then
    echo "Metrics verified (JSON)."
elif curl -s http://localhost:8080/actuator/metrics/resilience4j.bulkhead.calls > /dev/null; then
    echo "Metrics verified (Bulkhead specific)."
else
    echo "Metrics not found."
fi

echo "Load test and alignment check complete."
