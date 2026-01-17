# Production-Ready Payment Gateway (Async + Webhooks)

This project implements a scalable, asynchronous payment gateway system designed for high throughput and reliability. It features a microservices-based architecture handling payment processing, refunds, and webhook delivery using Redis job queues.

## 🚀 Features

*   **Asynchronous Processing**: Payments and refunds are offloaded to Redis queues and processed by dedicated workers.
*   **Robust Webhooks**: Reliable delivery with exponential backoff retries (up to 2 hours) and HMAC-SHA256 signature verification.
*   **Idempotency**: Prevents duplicate processing using `Idempotency-Key` headers (cached for 24 hours).
*   **Embeddable SDK**: A lightweight, iframe-based JavaScript SDK for secure payment integration.
*   **Merchant Dashboard**: React-based UI for transaction monitoring, webhook configuration, and documentation.
*   **Refund Management**: Full refund lifecycle management with amount validation and status tracking.

## 🛠 Tech Stack

*   **Backend**: Java (Spring Boot), Maven
*   **Database**: PostgreSQL 15
*   **Queue/Cache**: Redis 7
*   **Frontend**: React, Vite
*   **SDK Host**: Nginx (Webpack bundle)
*   **Infrastructure**: Docker, Docker Compose

## ⚡ Quick Start

### Prerequisites
*   Docker & Docker Compose

### Running the Application

1.  **Start all services**:
    ```bash
    docker-compose up -d --build
    ```
    *Note: The first build validates, tests, and packages the Maven project. It takes a few minutes.*

2.  **Verify Services**:
    Once started, the following services will be available:
    *   **API Service**: [http://localhost:8000](http://localhost:8000)
    *   **Merchant Dashboard**: [http://localhost:3000](http://localhost:3000)
    *   **Checkout / SDK**: [http://localhost:3001](http://localhost:3001)

3.  **Check System Status**:
    ```bash
    curl http://localhost:8000/api/v1/test/jobs/status
    ```
    Should return JSON with queue stats (e.g., `{"pending": 0, "worker_status": "running"}`).

## 🧪 Testing

### 1. Dashboard Login
*   **URL**: [http://localhost:3000](http://localhost:3000)
*   **Email**: `test@example.com`
*   **Password**: `password` (or any non-empty string)
*   *This logs you in as the pre-configured Test Merchant.*

### 2. Processing a Payment (via SDK)
Use the **Checkout Page** service manually or integrate the SDK:
1.  Open `http://localhost:3001/test.html` (if available) or use the Dashboard's **Docs** page.
2.  Initialize the SDK with the Test Merchant's API Key (`key_test_abc123`).

### 3. API & Webhooks
*   **Create Payment**: `POST /api/v1/payments`
*   **Webhooks**: Check the **Webhooks** tab in the Dashboard to see delivered events (`payment.success`, `refund.processed`).

## 📚 Documentation

Comprehensive developer documentation is built directly into the **Merchant Dashboard**. 
Once logged in, navigate to the **Docs** tab to verify:
*   API Usage (with `curl` examples)
*   SDK Integration Guides
*   Webhook Signature Verification (Node.js examples)
*   Idempotency implementation details

## 📂 Project Structure

*   `backend/`: Spring Boot application (API + Worker).
    *   `src/main/java/com/gateway/workers`: dedicated consumers for `queue:payment`, `queue:refund`, `queue:webhook`.
*   `frontend/`: React Dashboard for merchants.
*   `checkout-page/`: Serves the embeddable `checkout.js` SDK.
*   `docker-compose.yml`:Service orchestration (Redis, Postgres, API, Worker, Client).

## 🔧 Environment Variables

Configuration is managed via `docker-compose.yml`:
*   `REDIS_URL`: Redis connection string.
*   `TEST_MODE`: `true` enables mocked delays and deterministic outcomes.
*   `WEBHOOK_RETRY_INTERVALS_TEST`: Accelerates retry logic for testing purposes.

## 📝 API Reference

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/v1/payments` | Initiate async payment |
| `GET` | `/api/v1/payments/{id}` | Check payment status |
| `POST` | `/api/v1/payments/{id}/capture` | Capture authorized payment |
| `POST` | `/api/v1/payments/{id}/refunds` | Initiate refund |
| `GET` | `/api/v1/webhooks` | List webhook logs |
| `POST` | `/api/v1/webhooks/{id}/retry` | Manually retry webhook |
| `GET` | `/api/v1/test/jobs/status` | Monitor queue metrics |
