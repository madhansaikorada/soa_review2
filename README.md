# Insurance Claim Management - Microservices System Architecture

A complete, production-ready microservices architecture built with **Spring Boot 3**, **Spring Cloud Netflix Eureka**, **Spring Cloud LoadBalancer**, and **Robust JWT Authentication (JJWT 0.12.6)**.

---

## 🏗️ Architecture Overview

```
                          +-------------------------------+
                          |    Eureka Discovery Server    |
                          |          (Port: 8761)         |
                          +---------------+---------------+
                                          ^
           +------------------------------+-----------------------------+
           |                              |                             |
+----------+----------+        +----------+----------+        +---------+---------+
|     auth-service    |        |   customer-service  |        |   policy-service  |
|     (Port: 8085)    |        |     (Port: 8081)    |        |    (Port: 8083)   |
|   JWT Auth & Users  |        |    Customer CRUD    |        |    Policy CRUD    |
+---------------------+        +----------+----------+        +----+--------------+
                                          ^                        ^
                                          |   @LoadBalanced calls  |
                                          +-----------+------------+
                                                      |
                                           +----------+----------+
                                           |    claim-service    |
                                           |     (Port: 8082)    |
                                           |      Claim CRUD     |
                                           +----------+----------+
                                                      ^
                                                      |   @LoadBalanced calls
                                           +----------+----------+
                                           |  settlement-service |
                                           |     (Port: 8084)    |
                                           |   Settlement CRUD   |
                                           +---------------------+
```

---

## 📦 Services Breakdown

| Service | Port | Database | Primary Responsibility |
| :--- | :---: | :---: | :--- |
| **backend-project-eureka** | `8761` | — | Service Discovery & Registry |
| **auth-service** | `8085` | `auth_db` | JWT Authentication, BCrypt Hashing, Registration, Token Validation |
| **customer-service** | `8081` | `customer_db` | Customer CRUD & Profile Management |
| **policy-service** | `8083` | `policy_db` | Policy CRUD, Load-balanced Customer verification |
| **claim-service** | `8082` | `claim_db` | Claim CRUD, Load-balanced Customer & Policy validation |
| **settlement-service** | `8084` | `settlement_db` | Settlement CRUD, Load-balanced Claim & Customer settlement, Auto-updates claim status |

---

## 🔒 1. Robust and Secure JWT Authentication (`auth-service`)

### Key Security Features
- **HMAC-SHA256 Signing**: Built with JJWT 0.12.6 using a secure 384-bit cryptographic key.
- **BCrypt Password Hashing**: Passwords securely hashed with BCrypt before storage.
- **Stateless Session Management**: Fully stateless architecture using `SessionCreationPolicy.STATELESS`.
- **JWT Authentication Filter**: `JwtAuthenticationFilter` validates Bearer tokens on incoming requests.
- **Centralized Validation**: `/auth/validate` endpoint allows microservices and gateways to inspect and verify tokens.
- **Exception Protection**: Catches `ExpiredJwtException`, `MalformedJwtException`, `SecurityException`, and `UnsupportedJwtException`.

### Authentication Endpoints

#### 1. Register User
- **URL**: `POST http://localhost:8085/auth/register`
- **Request Body**:
```json
{
  "username": "agent_smith",
  "password": "SecurePassword123!",
  "email": "agent@insurance.com",
  "role": "AGENT"
}
```
- **Response** (201 Created):
```json
{
  "success": true,
  "message": "User successfully registered",
  "data": {
    "id": 1,
    "username": "agent_smith",
    "email": "agent@insurance.com",
    "role": "AGENT"
  }
}
```

#### 2. Login & Token Generation
- **URL**: `POST http://localhost:8085/auth/login`
- **Request Body**:
```json
{
  "username": "agent_smith",
  "password": "SecurePassword123!"
}
```
- **Response** (200 OK):
```json
{
  "success": true,
  "message": "Authentication successful",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "type": "Bearer",
    "username": "agent_smith",
    "role": "AGENT",
    "expiresIn": 86400000
  }
}
```

#### 3. Token Validation Endpoint
- **URL**: `GET http://localhost:8085/auth/validate`
- **Header**: `Authorization: Bearer <token>` (or `?token=<token>`)
- **Response** (200 OK):
```json
{
  "valid": true,
  "username": "agent_smith",
  "role": "AGENT",
  "message": "Token is valid"
}
```

---

## ⚖️ 2. CRUD Operations & Inter-Service Load Balancing

### How Spring Cloud Load Balancing Works
Each consuming microservice defines a `@LoadBalanced RestTemplate`:
```java
@Configuration
public class RestTemplateConfig {
    @Bean
    @LoadBalanced
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
```
When requests are made using service logical names (e.g., `http://customer-service/api/customers/1`), **Spring Cloud LoadBalancer** dynamically queries Eureka, retrieves all active IP and port instances of the service, and applies Round-Robin load distribution across them.

---

### Detailed CRUD APIs

### 👤 Customer Service (Port 8081)
- `GET /api/customers` - Get all customers
- `GET /api/customers/{id}` - Get customer by ID
- `GET /api/customers/email/{email}` - Find customer by email
- `POST /api/customers` - Create customer
```json
{
  "name": "John Doe",
  "email": "john.doe@example.com",
  "phone": "+1-555-0199",
  "address": "123 Market St, San Francisco, CA"
}
```
- `PUT /api/customers/{id}` - Update customer
- `DELETE /api/customers/{id}` - Delete customer

---

### 📜 Policy Service (Port 8083) - Inter-service Load Balancing
- `GET /api/policies` - Get all policies
- `GET /api/policies/{id}` - Get policy by ID
- `GET /api/policies/{id}/details` - **Load-balanced call**: Fetches policy and embeds customer details from `http://customer-service/api/customers/{customerId}`
- `GET /api/policies/customer/{customerId}` - Get all policies for a customer
- `POST /api/policies` - **Load-balanced validation**: Verifies customer exists in `customer-service` before creating policy
```json
{
  "customerId": 1,
  "policyNumber": "POL-2026-001",
  "policyType": "HEALTH",
  "premiumAmount": 350.00,
  "coverageAmount": 50000.00,
  "startDate": "2026-01-01",
  "endDate": "2027-01-01",
  "status": "ACTIVE"
}
```
- `PUT /api/policies/{id}` - Update policy
- `DELETE /api/policies/{id}` - Delete policy

---

### 📑 Claim Service (Port 8082) - Inter-service Load Balancing
- `GET /api/claims` - Get all claims
- `GET /api/claims/{id}` - Get claim by ID
- `GET /api/claims/{id}/details` - **Load-balanced call**: Fetches claim and embeds customer data from `http://customer-service` and policy data from `http://policy-service`
- `GET /api/claims/customer/{customerId}` - Get all claims for a customer
- `GET /api/claims/policy/{policyId}` - Get all claims for a policy
- `GET /api/claims/status/{status}` - Filter claims by status (`PENDING`, `APPROVED`, `REJECTED`, `SETTLED`)
- `POST /api/claims` - **Load-balanced validation**:
  - Validates customer exists via `http://customer-service`
  - Validates policy exists and is ACTIVE via `http://policy-service`
  - Validates `claimAmount <= policy.coverageAmount`
```json
{
  "customerId": 1,
  "policyId": 1,
  "claimType": "HOSPITALIZATION",
  "claimAmount": 4500.00,
  "description": "Emergency hospitalization claim for surgery",
  "status": "PENDING"
}
```
- `PUT /api/claims/{id}` - Update claim
- `PUT /api/claims/{id}/status?status=APPROVED` - Update claim status (e.g., `APPROVED`, `REJECTED`)
- `DELETE /api/claims/{id}` - Delete claim

---

### 💳 Settlement Service (Port 8084) - Inter-service Load Balancing
- `GET /api/settlements` - Get all settlements
- `GET /api/settlements/{id}` - Get settlement by ID
- `GET /api/settlements/{id}/details` - **Load-balanced call**: Fetches settlement + claim details + customer details
- `GET /api/settlements/claim/{claimId}` - Get settlement by claim ID
- `GET /api/settlements/customer/{customerId}` - Get settlements by customer ID
- `POST /api/settlements` - **Load-balanced orchestration**:
  - Validates claim exists in `claim-service`
  - Validates customer exists in `customer-service`
  - Validates settlement amount does not exceed claim amount
  - **Auto-updates claim status**: Sends a `PUT` request via `@LoadBalanced RestTemplate` to `http://claim-service/api/claims/{claimId}/status?status=SETTLED`
```json
{
  "claimId": 1,
  "customerId": 1,
  "settlementAmount": 4500.00,
  "settlementDate": "2026-11-28",
  "paymentMethod": "DIRECT_DEPOSIT",
  "status": "COMPLETED"
}
```
- `PUT /api/settlements/{id}` - Update settlement
- `DELETE /api/settlements/{id}` - Delete settlement

---

## 🚀 Execution & Startup Order

Always start the services in the following order:

1. **`backend-project-eureka`**: Run `BackendProjectEurekaApplication.java`
   - Dashboard: `http://localhost:8761`
2. **`auth-service`**: Run `AuthServiceApplication.java` (Port 8085)
3. **`customer-service`**: Run `CustomerServiceApplication.java` (Port 8081)
4. **`policy-service`**: Run `PolicyServiceApplication.java` (Port 8083)
5. **`claim-service`**: Run `ClaimServiceApplication.java` (Port 8082)
6. **`settlement-service`**: Run `SettlementServiceApplication.java` (Port 8084)

Once registered, navigate to `http://localhost:8761` to verify all 5 microservices appear as `UP` in the Eureka dashboard.
