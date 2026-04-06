# Finance Dashboard Backend

A RESTful backend system for managing financial records with role-based access
control, built with Spring Boot and MySQL.

---

## Table of Contents

- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Database Design](#database-design)
- [Getting Started](#getting-started)
- [Authentication](#authentication)
- [API Reference](#api-reference)
- [Role Permissions](#role-permissions)
- [Assumptions & Tradeoffs](#assumptions--tradeoffs)

---

## Tech Stack

| Layer        | Technology              | Reason                                              |
|--------------|-------------------------|-----------------------------------------------------|
| Framework    | Spring Boot 3.2         | Industry standard, auto-configuration, embedded Tomcat |
| Database     | MySQL 8                 | ACID compliance, strong relational model, powerful aggregations |
| ORM          | Spring Data JPA         | Clean repository abstraction, derived queries       |
| Validation   | Jakarta Bean Validation | Declarative, annotation-driven input validation     |
| Security     | BCrypt                  | Industry standard password hashing with auto-salting |
| Build Tool   | Maven                   | Dependency management and build lifecycle           |

### Why MySQL over MongoDB

This system has well-defined relationships (User → FinancialRecord),
requires complex aggregations (GROUP BY, SUM for dashboard),
and deals with financial data that demands ACID compliance.
MongoDB would add complexity without benefit here — its strengths
(dynamic schemas, horizontal scaling) are not needed for this use case.

---

## Architecture

HTTP Request
│
▼
┌─────────────┐
│  AuthFilter  │  Validates X-User-Id header, loads user, checks ACTIVE status
└──────┬──────┘
│
▼
┌─────────────┐
│  Controller  │  Handles HTTP mapping, delegates to service (zero business logic)
└──────┬──────┘
│
▼
┌─────────────┐
│   Service    │  Business logic, RBAC checks, entity mapping
└──────┬──────┘
│
▼
┌─────────────┐
│ Repository   │  Spring Data JPA interfaces with custom aggregation queries
└──────┬──────┘
│
▼
┌─────────────┐
│    MySQL     │  Persistent storage with indexes on frequently filtered columns
└─────────────┘


All exceptions are handled by a single `GlobalExceptionHandler`
returning consistent JSON error responses.

---

## Database Design

### Entities

**users**
| Column        | Type         | Notes                        |
|---------------|--------------|------------------------------|
| id            | BIGINT PK    | Auto increment               |
| name          | VARCHAR      | Not null                     |
| email         | VARCHAR      | Unique, not null             |
| password_hash | VARCHAR      | BCrypt hashed, never plain   |
| role          | ENUM         | ADMIN, ANALYST, VIEWER       |
| status        | ENUM         | ACTIVE, INACTIVE             |
| created_at    | DATETIME     | Auto-set by Hibernate        |
| updated_at    | DATETIME     | Auto-updated by Hibernate    |

**financial_records**
| Column      | Type           | Notes                          |
|-------------|----------------|--------------------------------|
| id          | BIGINT PK      | Auto increment                 |
| amount      | DECIMAL(15,2)  | BigDecimal — exact precision   |
| type        | ENUM           | INCOME, EXPENSE                |
| category    | VARCHAR        | Salary, Rent, Utilities etc.   |
| date        | DATE           | Transaction date               |
| description | VARCHAR(500)   | Optional                       |
| created_by  | BIGINT FK      | References users.id            |
| created_at  | DATETIME       | Auto-set by Hibernate          |
| updated_at  | DATETIME       | Auto-updated by Hibernate      |

### Indexes
Indexes are defined on `type`, `category`, `date`, and `created_by`
in `financial_records` to ensure dashboard aggregation queries
remain performant as data grows.

### Relationship
One User → Many FinancialRecords (one-to-many).
Records are never deleted when a user is deactivated — referential
integrity is preserved and the audit trail remains intact.

---

## Getting Started

### Prerequisites
- Java 17
- Maven 3.8+
- MySQL 8.0+

### Setup

**1. Clone the repository**
```bash
git clone https://github.com/yourusername/finance-dashboard.git
cd finance-dashboard
```

**2. Create the database**
```sql
CREATE DATABASE finance_dashboard;
```

**3. Configure credentials**

Open `src/main/resources/application.properties` and update:
```properties
spring.datasource.username=your_mysql_username
spring.datasource.password=your_mysql_password
```

**4. Run the application**
```bash
mvn spring-boot:run
```

The server starts on `http://localhost:8080`.
Tables are created automatically on first run.

**5. Insert the first admin user**
```sql
INSERT INTO users (name, email, password_hash, role, status, created_at, updated_at)
VALUES (
    'Super Admin',
    'admin@zorvyn.com',
    '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2uheWG/igi.',
    'ADMIN',
    'ACTIVE',
    NOW(),
    NOW()
);
```
Password for this user is `password`. Use `X-User-Id: 1` in all requests.

---

## Authentication

This system uses a mock header-based authentication suitable for
local development and assessment purposes.

Every request must include the following header:

X-User-Id: <user_id>

The `AuthFilter` intercepts every request, loads the user from the
database, verifies they are `ACTIVE`, and makes their identity
available throughout the request lifecycle via `UserContext`.

**In a production system**, this would be replaced with JWT bearer
token authentication. The architecture is designed for this —
only the `AuthFilter` would change, the rest of the system
(service layer RBAC, UserContext) remains identical.

---

## API Reference

All responses follow a consistent envelope:
```json
{
  "success": "true | false",
  "message": "Human readable message",
  "data": { "..." },
  "errors": { "..." },
  "timestamp": "2025-01-15T10:30:00"
}
```

---

### User Management

| Method | Endpoint          | Access | Description          |
|--------|-------------------|--------|----------------------|
| POST   | /api/users        | ADMIN  | Create a new user    |
| GET    | /api/users        | ADMIN  | Get all users        |
| GET    | /api/users/me     | ALL    | Get own profile      |
| GET    | /api/users/{id}   | ADMIN  | Get user by ID       |
| PUT    | /api/users/{id}   | ADMIN  | Update user          |
| DELETE | /api/users/{id}   | ADMIN  | Deactivate user      |

**Create User — POST /api/users**
```json
{
  "name": "Riya Sharma",
  "email": "riya@zorvyn.com",
  "password": "riya1234",
  "role": "VIEWER"
}
```

**Update User — PUT /api/users/{id}**
```json
{
  "name": "Riya Sharma Updated",
  "role": "ANALYST",
  "status": "INACTIVE"
}
```
All fields optional — only provided fields are updated.

---

### Financial Records

| Method | Endpoint            | Access | Description                     |
|--------|---------------------|--------|---------------------------------|
| POST   | /api/records        | ADMIN  | Create a financial record       |
| GET    | /api/records        | ALL    | Get records (with filters)      |
| GET    | /api/records/{id}   | ALL    | Get record by ID                |
| PUT    | /api/records/{id}   | ADMIN  | Update a record                 |
| DELETE | /api/records/{id}   | ADMIN  | Delete a record                 |

**Create Record — POST /api/records**
```json
{
  "amount": 85000.00,
  "type": "INCOME",
  "category": "Salary",
  "date": "2025-01-15",
  "description": "Monthly salary"
}
```

**Filtering — GET /api/records**

| Parameter   | Type       | Example              |
|-------------|------------|----------------------|
| type        | ENUM       | ?type=INCOME         |
| category    | String     | ?category=Salary     |
| startDate   | yyyy-MM-dd | ?startDate=2025-01-01|
| endDate     | yyyy-MM-dd | ?endDate=2025-12-31  |

All parameters are optional and combinable:

GET /api/records?type=EXPENSE&category=Rent&startDate=2025-01-01

---

### Dashboard

| Method | Endpoint                        | Access         | Description               |
|--------|---------------------------------|----------------|---------------------------|
| GET    | /api/dashboard/summary          | ALL            | Full dashboard summary    |
| GET    | /api/dashboard/category-totals  | ANALYST, ADMIN | Category-wise totals      |
| GET    | /api/dashboard/trends           | ANALYST, ADMIN | Monthly income/expense    |
| GET    | /api/dashboard/recent           | ALL            | Last 5 records            |

**Category Totals**

GET /api/dashboard/category-totals?type=EXPENSE

**Sample Summary Response**
```json
{
  "totalIncome": 97000.00,
  "totalExpenses": 32000.00,
  "netBalance": 65000.00,
  "categoryTotals": { "Rent": 27500.00, "Utilities": 4500.00 },
  "monthlyIncome": { "2025-01": 85000.00, "2025-02": 12000.00 },
  "monthlyExpenses": { "2025-01": 18000.00, "2025-02": 14000.00 },
  "recentRecords": [...],
  "totalRecords": 4,
  "incomeCount": 2,
  "expenseCount": 3
}
```

---

## Role Permissions

| Action                      | VIEWER | ANALYST | ADMIN |
|-----------------------------|--------|---------|-------|
| View financial records      | ✅     | ✅      | ✅    |
| Filter records              | ✅     | ✅      | ✅    |
| View dashboard summary      | ✅     | ✅      | ✅    |
| View recent records         | ✅     | ✅      | ✅    |
| View category analytics     | ❌     | ✅      | ✅    |
| View monthly trends         | ❌     | ✅      | ✅    |
| Create financial records    | ❌     | ❌      | ✅    |
| Update financial records    | ❌     | ❌      | ✅    |
| Delete financial records    | ❌     | ❌      | ✅    |
| Create / manage users       | ❌     | ❌      | ✅    |
| Deactivate users            | ❌     | ❌      | ✅    |

---

## Assumptions & Tradeoffs

**Authentication**
Mock header-based auth (`X-User-Id`) is used for simplicity.
In production this would be JWT with refresh tokens.
The architecture isolates this concern in `AuthFilter` — replacing
it with JWT requires no changes to any other layer.

**Soft Delete for Users**
Users are deactivated (INACTIVE) rather than hard deleted.
This preserves referential integrity — financial records reference
their creator. Deleting the user would orphan those records.

**Hard Delete for Financial Records**
Records are hard deleted in this implementation.
In production, soft delete with a `deletedAt` timestamp would
be preferred to maintain audit trails — a regulatory requirement
for financial systems.

**Role Model**
Roles are stored as an ENUM on the User entity rather than a
separate roles table. This is appropriate because roles are a
fixed, closed set. A separate table would be warranted only if
roles needed dynamic permissions or hierarchical inheritance.

**Password Storage**
BCrypt with default cost factor (10). Passwords are hashed on
creation and never stored or returned in plain text.
No password update endpoint is implemented — straightforward
to add as a follow-up.

**Admin Safety Guard**
The system prevents deactivating or demoting the last active ADMIN
to avoid a lockout scenario where no one can manage the system.

**BigDecimal for Amounts**
All financial amounts use `DECIMAL(15,2)` in MySQL and `BigDecimal`
in Java. Floating point types (`double`, `float`) cannot represent
decimal fractions exactly and are never appropriate for money.

---

## What I Would Add With More Time

- **JWT Authentication** — replace mock header auth with
  stateless JWT bearer tokens
- **Pagination** — `Pageable` on record listing endpoints
  for large datasets
- **Soft Delete for Records** — `deletedAt` timestamp
  for audit trail compliance
- **Unit Tests** — service layer tests with Mockito,
  repository tests with H2 in-memory database

---

