# Resilient Multi-Tenant API with Bulkhead Pattern

This project implements a resilient REST API using Java, Spring Boot, and Resilience4j. It features multi-tenant isolation using the Bulkhead pattern, ensuring that resource exhaustion or heavy load from one tenant does not impact others.

## Features
- **Multi-Tenancy**: Identified via the `X-Tenant-ID` header.
- **Bulkhead Pattern**: Dynamic bulkhead creation per tenant using Resilience4j.
- **Observability**: Prometheus metrics enabled via Spring Boot Actuator.
- **Containerized**: Fully orchestrated with Docker and Docker Compose.
- **Fault Tolerance**: Returns `429 Too Many Requests` when a tenant's concurrent limit is reached.

## Prerequisites
- Docker and Docker Compose
- `bash` (for load testing script)

## Setup and Execution

1. **Clone the repository** (if applicable).
2. **Environment Variables**: Create a `.env` file from `.env.example`.
   ```bash
   cp .env.example .env
   ```
3. **Build and Run**:
   ```bash
   docker-compose up --build -d
   ```
4. **Health Check**:
   ```bash
   curl http://localhost:8080/api/health
   ```

## Load Testing

The `load-test.sh` script demonstrates the Bulkhead pattern in action:
1. It saturates the bulkhead for `tenant-a` by sending many concurrent requests to a slow endpoint.
2. It simultaneously sends a request for `tenant-b`.
3. **Observation**: `tenant-a` requests will eventually fail with `429`, while `tenant-b` remains responsive.

Run the test:
```bash
chmod +x load-test.sh
./load-test.sh
```

## Metrics

Prometheus metrics are available at:
`http://localhost:8080/actuator/prometheus`

Key metrics to watch:
- `resilience4j_bulkhead_active_thread_count`
- `resilience4j_bulkhead_available_concurrent_calls`

## Architecture

- **TenantInterceptor**: Extracts tenant ID from headers and populates `TenantContext`.
- **TenantBulkheadManager**: Dynamically manages Resilience4j `Bulkhead` instances per tenant.
- **GlobalExceptionHandler**: Maps `BulkheadFullException` to HTTP `429`.
