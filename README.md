# Payment Gateway Simulation

A production-ready simulaton of a payment gateway featuring a Java Spring Boot API, React Dashboard, Hosted Checkout Page, and PostgreSQL database.

## 🚀 Quick Start

1.  **Start Services**:
    ```bash
    docker-compose up -d --build
    ```
    *Wait ~30 seconds for all services to initialize.*

2.  **Access Applications**:
    *   **Dashboard**: [http://localhost:3000](http://localhost:3000)
        *   *Login*: `test@example.com` / `(any password)`
    *   **API**: [http://localhost:8000](http://localhost:8000)
    *   **Checkout Mock**: [http://localhost:3001](http://localhost:3001)

## 🛠 Project Structure

*   **backend/**: Spring Boot REST API (Port 8000). Handles orders, payments, and business logic.
*   **frontend/**: React Dashboard (Port 3000). for merchants to view analytics and transactions.
*   **checkout-page/**: Hosted payment page (Port 3001). logic for collecting payment details.
*   **docker-compose.yml**: Orchestrates the 3 microservices + PostgreSQL database.

## 🧪 Testing & Verification

### 1. Manual Testing Flow
1.  **Login** to the [Dashboard](http://localhost:3000).
2.  Copy your **API Key** and **Secret** from the home screen.
3.  **Create an Order** (Choose your terminal):

    **Bash (Mac/Linux/Git Bash):**
    ```bash
    curl -X POST http://localhost:8000/api/v1/orders \
      -H "Content-Type: application/json" \
      -H "X-Api-Key: key_test_abc123" \
      -H "X-Api-Secret: secret_test_xyz789" \
      -d '{"amount": 50000, "currency": "INR", "receipt": "test_1"}'
    ```

    **PowerShell (Windows):**
    ```powershell
    Invoke-RestMethod -Uri "http://localhost:8000/api/v1/orders" `
      -Method Post `
      -Headers @{ "X-Api-Key" = "key_test_abc123"; "X-Api-Secret" = "secret_test_xyz789"; "Content-Type" = "application/json" } `
      -Body '{"amount": 50000, "currency": "INR", "receipt": "test_1"}'
    ```

4.  **Complete the Payment**:
    *   **Option A (Checkout UI)**:
        *   Copy the `id` from the previous step (e.g., `order_123`).
        *   Go to: `http://localhost:3001/checkout?order_id=<YOUR_ORDER_ID>`
        *   Pay using UPI (`test@bank`) or Card (`Test Visa: 4111 1111 1111 1111`).
    *   **Option B (API - Card Payment)**:
        ```powershell
        # Replace <ORDER_ID> below
        Invoke-RestMethod -Uri "http://localhost:8000/api/v1/payments" `
          -Method Post `
          -Headers @{ "X-Api-Key" = "key_test_abc123"; "X-Api-Secret" = "secret_test_xyz789"; "Content-Type" = "application/json" } `
          -Body '{"order_id": "<ORDER_ID>", "method": "card", "card": {"number": "4111111111111111", "expiry_month": "12", "expiry_year": "2030", "cvv": "123", "holder_name": "Test User"}}'
        ```

## ❓ Troubleshooting & FAQ

**Q: Transactions are not showing in the Dashboard?**
*   **Fix**: Try opening the Dashboard in an **Incognito Window** or clear your browser cache.
*   **Reason**: Stale `localStorage` data can prevent new data from loading.

**Q: How do I clear all data and start fresh?**
*   Run the following command in your terminal:
    ```bash
    docker-compose down -v
    docker-compose up -d --build
    ```
    *(The `-v` flag deletes the database volume, removing all orders/payments)*.

## 📚 API Reference

**Base URL**: `http://localhost:8000`

| Method | Endpoint | Description | Auth Required |
| :--- | :--- | :--- | :--- |
| `GET` | `/health` | Check system status | No |
| `POST` | `/api/v1/orders` | Create a new payment order | Yes |
| `POST` | `/api/v1/payments` | Process a payment | Yes |
| `GET` | `/api/v1/analytics` | Fetch merchant analytics | Yes |
