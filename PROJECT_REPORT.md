# Vehicle Service Centre Job Card Management System — Project Report

**Course Name:** Java Full Stack Development  
**Course Code:** `26AM3SDL1A`  
**Evaluation Total:** 50 Marks  

### Team Members
| Name | USN | GitHub | Primary Role |
| --- | --- | --- | --- |
| Harsha Vardhan Reddy B | `1BM25AI034` | `@harshavardhanai25` | Backend (`src/`, `database/`), REST APIs, Analytics, Documentation |
| Amit Hipparagi | `1BM25AI020` | `@amithipparagi1` | Frontend (`frontend/`), Angular UI & Integration |
| Basavaraj Gadadi | `1BM25AI035` | — | Frontend (`frontend/`), Angular UI & Integration |

---

## 1. Problem Statement & Objectives

### Problem Statement
Small and mid-sized vehicle service centres often rely on paper registers or spreadsheets to track customers, vehicles, mechanic assignments, service bookings, and job cards. This leads to duplicate registrations, missed promised dates, double-booked technicians, inconsistent status updates, and slow estimate/invoice generation.

### Objectives
- Provide a unified full-stack web application to manage **Customers**, **Vehicles**, **Technicians**, **Service Bookings**, and **Job Cards**.
- Enforce real-world **business rules** (unique registration numbers, 1-to-1 booking-to-job-card mapping, valid status transitions, automatic technician availability updates, non-deletable job cards).
- Implement **comprehensive client-side and server-side validation** with clear inline and JSON error messages.
- Deliver **value-added features** including an analytics dashboard with charts, printable GST estimate/invoice view, CSV export, live search/filtering, and interactive OpenAPI/Swagger documentation.

---

## 2. Technology Stack

| Layer | Technology | Version |
| --- | --- | --- |
| **Backend Framework** | Java / Spring Boot | Java 17 target / Spring Boot 3.5.8 |
| **API & Validation** | Spring Web MVC + Jakarta Bean Validation | Included in Boot 3.5.8 |
| **Persistence / ORM** | Spring Data JPA / Hibernate | Included in Boot 3.5.8 |
| **API Documentation** | `springdoc-openapi-starter-webmvc-ui` (Swagger UI) | 2.8.5 |
| **Database** | MySQL 8 (production) / H2 in MySQL mode (test/quick run) | MySQL 8.0 / H2 |
| **Frontend Framework** | Angular (Standalone Components, Router, FormsModule, HttpClient) | Angular 19.2 |
| **Build & Testing** | Maven 3, JUnit 5, Spring MockMvc, Angular CLI / esbuild | — |

---

## 3. System Architecture

```mermaid
flowchart LR
    User["Service Advisor / User (Browser)"]
    Angular["Angular 19 SPA (localhost:4200)"]
    Proxy["Dev Proxy (/api -> :8080) & CORS"]
    Controllers["REST Controllers (/api/*)"]
    Swagger["Swagger UI (/swagger-ui.html)"]
    Services["Service Layer (Business Rules & @Transactional)"]
    Repos["Spring Data JPA Repositories"]
    DB[("MySQL 8 / H2 Database")]

    User --> Angular
    Angular --> Proxy
    Proxy --> Controllers
    User --> Swagger
    Swagger --> Controllers
    Controllers --> Services
    Services --> Repos
    Repos --> DB
```

### Layered Backend Design (`src/main/java/com/vehicle/service/`)
- `api/` — REST controllers (`CustomerController`, `VehicleController`, `TechnicianController`, `BookingController`, `JobCardController`, `DashboardController`)
- `api/dto/` — Validated Java record DTOs (`Requests`, `DashboardSummary`)
- `api/config/` — CORS configuration (`WebConfig`)
- `service/` — Transactional business rules, state machine validation, analytics aggregation
- `repository/` — Spring Data JPA repository interfaces
- `domain/` — JPA entities and status enums
- `exception/` — Custom exceptions and `GlobalExceptionHandler` returning structured JSON errors

---

## 4. Database Design & ER Diagram

```mermaid
erDiagram
    CUSTOMERS ||--o{ VEHICLES : owns
    VEHICLES ||--o{ SERVICE_BOOKINGS : has
    SERVICE_BOOKINGS ||--o| JOB_CARDS : opens
    TECHNICIANS ||--o{ JOB_CARDS : assigned_to

    CUSTOMERS {
        bigint customer_id PK
        varchar full_name
        varchar phone
        varchar email
        varchar address
    }

    VEHICLES {
        bigint vehicle_id PK
        bigint customer_id FK
        varchar registration_number UK
        varchar make
        varchar model
        int vehicle_year
        varchar fuel_type
    }

    TECHNICIANS {
        bigint technician_id PK
        varchar technician_code UK
        varchar full_name
        varchar skill_area
        varchar phone
        varchar availability_status
    }

    SERVICE_BOOKINGS {
        bigint booking_id PK
        varchar booking_number UK
        bigint vehicle_id FK
        date booking_date
        varchar booking_status
        varchar description
    }

    JOB_CARDS {
        bigint job_card_id PK
        bigint booking_id FK, UK
        bigint technician_id FK
        date opened_date
        date promised_date
        decimal labour_estimate
        varchar job_status
        varchar completion_notes
    }
```

SQL scripts are stored in `database/schema.sql` and `database/sample-data.sql`.

---

## 5. Business Rules & Status Workflow

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> IN_PROGRESS
    OPEN --> ON_HOLD
    OPEN --> CANCELLED
    IN_PROGRESS --> ON_HOLD
    IN_PROGRESS --> COMPLETED
    IN_PROGRESS --> CANCELLED
    ON_HOLD --> IN_PROGRESS
    ON_HOLD --> COMPLETED
    ON_HOLD --> CANCELLED
    COMPLETED --> DELIVERED
    DELIVERED --> [*]
    CANCELLED --> [*]
```

Key enforced rules:
1. **Unique Keys:** Vehicle `registrationNumber`, Technician `technicianCode`, and Booking `bookingNumber` must be unique (case-insensitive check returning HTTP `409 Conflict`).
2. **1-to-1 Booking to Job Card:** Only one job card can exist per service booking; cancelled/completed/delivered bookings cannot open a new job card.
3. **Technician Leave & Auto-Availability:** Technicians marked `ON_LEAVE` cannot be assigned to new job cards. Opening/activating a job card sets the technician to `BUSY`; moving it to `COMPLETED`, `DELIVERED`, or `CANCELLED` automatically releases the technician back to `AVAILABLE` if no other active job card exists.
4. **Synchronized Status:** Updating a job card status syncs the parent booking status (and vice versa).
5. **Date Integrity:** `promisedDate` cannot be earlier than `openedDate`.
6. **Referential Protection:** Customers with vehicles, vehicles with bookings, technicians with job cards, and bookings with job cards cannot be deleted. **Job cards cannot be deleted** to preserve audit history.

---

## 6. REST API Documentation

Interactive documentation is served live when the backend is running:
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

| Resource | Endpoint | Method | Purpose | Success Status |
| --- | --- | --- | --- | --- |
| **Dashboard** | `/api/dashboard/summary` | `GET` | Counts, status distributions, labour revenue totals, 5 recent job cards | `200 OK` |
| **Customers** | `/api/customers` | `GET`, `POST` | List all / create customer | `200`, `201` |
| | `/api/customers/{id}` | `GET`, `PUT`, `DELETE` | Fetch / update / delete customer | `200`, `200`, `204` |
| **Vehicles** | `/api/vehicles` | `GET`, `POST` | List all / register vehicle | `200`, `201` |
| | `/api/vehicles/{id}` | `GET`, `PUT`, `DELETE` | Fetch / update / delete vehicle | `200`, `200`, `204` |
| **Technicians** | `/api/technicians` | `GET`, `POST` | List all / create technician | `200`, `201` |
| | `/api/technicians/{id}` | `GET`, `PUT`, `DELETE` | Fetch / update / delete technician | `200`, `200`, `204` |
| **Bookings** | `/api/service-bookings` (alias `/api/bookings`) | `GET`, `POST` | List all / create booking | `200`, `201` |
| | `/api/service-bookings/{id}` | `GET`, `PUT`, `DELETE` | Fetch / update / delete booking | `200`, `200`, `204` |
| | `/api/service-bookings/{id}/status` | `PATCH` | Validated status transition | `200` |
| **Job Cards** | `/api/job-cards` | `GET`, `POST` | List all / open job card | `200`, `201` |
| | `/api/job-cards/{id}` | `GET`, `PUT`, `DELETE` | Fetch / update / blocked delete (`409`) | `200`, `200`, `409` |
| | `/api/job-cards/{id}/status` | `PATCH` | Validated status transition | `200` |
| | `/api/job-cards/export` | `GET` | Download RFC-4180 CSV report (`text/csv`) | `200` |

### Error Response Format (`GlobalExceptionHandler`)
```json
{
  "timestamp": "2026-12-28T12:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "fields": {
    "phone": "Phone number must contain 7 to 15 digits (spaces, +, -, () allowed)"
  }
}
```
Handled HTTP codes: `400 Bad Request` (validation / malformed body / type mismatch), `404 Not Found`, `409 Conflict` (duplicate / business rule / DB constraint).

---

## 7. Frontend Architecture, Routing & Validations

### Angular Routes (`frontend/src/app/app.routes.ts`)
| Route | Component | Guard / Purpose |
| --- | --- | --- |
| `/` | `HomeComponent` | Analytics dashboard, status bar chart, technician donut chart, revenue summary |
| `/customers`, `/customers/edit/:id` | `CustomersComponent` | CRUD + search + parameterized edit + `unsavedChangesGuard` |
| `/vehicles`, `/vehicles/edit/:id` | `VehiclesComponent` | CRUD + search + parameterized edit + `unsavedChangesGuard` |
| `/technicians`, `/technicians/edit/:id` | `TechniciansComponent` | CRUD + search/status filter + parameterized edit + `unsavedChangesGuard` |
| `/bookings`, `/bookings/edit/:id` | `BookingsComponent` | CRUD + search/status filter + status PATCH + `unsavedChangesGuard` |
| `/job-cards`, `/job-cards/edit/:id` | `JobCardsComponent` | Create/Update + search/status filter + CSV export + `unsavedChangesGuard` |
| `/job-cards/:id` | `JobCardDetailComponent` | Printable estimate/invoice with 9% CGST + 9% SGST calculation |
| `**` | `NotFoundComponent` | 404 fallback page with link back to Dashboard |

### Form-Level Validations (Dual Layer: Angular + Jakarta Validation)
- **Customers:** `fullName` (required, non-blank, 2–255 chars), `phone` (required, 7–15 digit phone pattern), `email` (valid email format, max 255), `address` (max 500).
- **Vehicles:** `customerId` (required), `registrationNumber` (required, 4–20 alphanumeric/hyphen/space), `make` & `model` (required, non-blank, max 100), `year` (`1886–2100`), `fuelType` (max 50).
- **Technicians:** `technicianCode` (required, 3–20 alphanumeric/hyphen), `fullName` (required, 2–255 chars), `skillArea` (max 255), `phone` (optional, valid phone pattern).
- **Bookings:** `bookingNumber` (required, 3–30 alphanumeric/hyphen), `vehicleId` (required), `bookingDate` (required), `description` (max 2000).
- **Job Cards:** `bookingId`, `technicianId`, `openedDate` (required), `promisedDate` (must be `>= openedDate` cross-field rule), `labourEstimate` (`0.01` to `10,000,000.00`, max 2 decimals), `completionNotes` (max 2000).

### Async Integration & UX
- Typed TypeScript request/response interfaces in `models.ts` and `ApiService`.
- `forkJoin` + `finalize` for parallel multi-entity loading with unified error handling and Retry/Reload buttons.
- Loading spinners, `Saving...` / `Deleting...` / `Exporting...` states preventing double-submission.
- `CanDeactivateFn` (`unsavedChangesGuard`) warns before navigating away from dirty forms.

---

## 8. Value-Added Features
1. **Analytics Dashboard API & Charts:** `GET /api/dashboard/summary` powering a CSS horizontal bar chart (Job Card statuses), SVG donut chart (Technician availability), and active/completed/total labour revenue cards — no external chart CDN required.
2. **Printable Estimate / Invoice (`/job-cards/:id`):** Shows customer, vehicle, technician, schedule, notes, CGST (9%), SGST (9%), and grand total, with `@media print` styling for clean PDF printing.
3. **CSV Export API (`GET /api/job-cards/export`):** Downloads RFC-4180 escaped CSV (with formula-injection protection) directly from the Dashboard and Job Cards pages.
4. **Live Search & Status Filtering:** Instant search/filter toolbars on every CRUD module.
5. **Interactive Swagger / OpenAPI Docs:** Live endpoint testing at `/swagger-ui.html`.

---

## 9. Testing Summary
Automated integration tests in `src/test/java/com/vehicle/service/VehicleServiceApiTest.java` use `@SpringBootTest`, `@AutoConfigureMockMvc`, `@ActiveProfiles("test")` (H2 in MySQL mode), and `@Transactional`:
- `createsCustomerAndRejectsInvalidInput` — verifies `201 Created` and `400 Bad Request` field errors (`fullName`, `phone`, `email`).
- `rejectsDuplicateVehicleRegistrationNumber` — verifies `409 Conflict` on duplicate plate.
- `jobCardCannotBeDeleted` — verifies delete protection.
- `dashboardSummaryAndCsvExportWorkEndToEnd` — tests customer → vehicle → technician → booking → invalid date rejection → job card creation → `GET /api/dashboard/summary` → `GET /api/job-cards/export` → `PATCH` status releasing technician back to `AVAILABLE` → `DELETE` returning `409 Conflict`.

**Verified Test & Build Results:**
- **Backend (`mvn test`):** `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`, `5.762 s` test execution / `14.190 s` total).
- **Frontend (`npm run build`):** `Application bundle generation complete` (`7.314 s`, initial bundle `410.43 kB` raw / `101.18 kB` estimated transfer; zero errors or budget warnings).

---

## 10. Module Screenshots *(Insert Before Final Submission)*
1. **Dashboard & Analytics Charts** (`/`) — *[Insert screenshot]*
2. **Customers Module with Inline Validation & Search** (`/customers`) — *[Insert screenshot]*
3. **Vehicles Module & Edit Route** (`/vehicles/edit/:id`) — *[Insert screenshot]*
4. **Technicians Module & Status Filter** (`/technicians`) — *[Insert screenshot]*
5. **Service Bookings & Workflow Status Transitions** (`/bookings`) — *[Insert screenshot]*
6. **Job Cards List & CSV Export** (`/job-cards`) — *[Insert screenshot]*
7. **Printable Job Card Invoice / GST Estimate** (`/job-cards/:id`) — *[Insert screenshot]*
8. **Swagger UI API Documentation** (`http://localhost:8080/swagger-ui.html`) — *[Insert screenshot]*

---

## 11. Conclusion & Future Scope
The Vehicle Service Centre Job Card Management System delivers end-to-end CRUD persistence, dual-layer validation, robust workflow enforcement, parameterized routing with guards, analytics visualizations, CSV export, printable GST invoices, and live OpenAPI documentation.

**Future Enhancements:**
- JWT-based role authentication (`ADMIN`, `SERVICE_ADVISOR`, `TECHNICIAN`).
- Email/SMS notifications on booking confirmation and vehicle delivery readiness.
- Parts inventory management with itemized spare-part billing and online payment gateway integration.

---

## 12. Viva Voce Quick-Reference
- **Why Controller → Service → Repository?** Separation of concerns: HTTP mapping, transactional business logic, and JPA persistence stay modular and testable.
- **Why `@Transactional`?** Guarantees atomicity (e.g., creating a job card updates both booking status and technician status in one database transaction).
- **Why DTO records (`Requests.java`)?** Prevents mass-assignment vulnerabilities, decouples API payloads from JPA entities, and cleanly attaches Jakarta validation annotations.
- **How does Angular talk to Spring Boot?** `ApiService` uses `HttpClient` calling `/api/...`; during dev `proxy.conf.json` forwards `/api` to `localhost:8080`, and `WebConfig` enables CORS for `localhost:4200`.
- **What is `CanDeactivateFn`?** An Angular functional route guard invoked before leaving a route; `unsavedChangesGuard` prompts confirmation if a form is dirty.
- **What is `forkJoin`?** An RxJS operator that runs multiple HTTP observables in parallel and emits once all complete, used for clean loading states on pages needing related dropdown data.
- **How does Spring Boot validate inputs?** `@Valid` triggers Jakarta Bean Validation; failures throw `MethodArgumentNotValidException`, caught by `GlobalExceptionHandler` to return HTTP `400` with a `fields` map.
