# Vehicle Service Centre Job Card Management System

A full-stack college project (`26AM3SDL1A` — Java Full Stack Development) built using **Java Spring Boot 3.5.8** (backend) and **Angular 19** (frontend).

See [PROJECT_REPORT.md](PROJECT_REPORT.md) for the complete project report (problem statement, Mermaid architecture/ER/state diagrams, API docs, validation summary, testing overview, and viva Q&A).

## Team

- **Backend (`src/`, `database/`)**: Harsha Vardhan Reddy B (1BM25AI034) (`@harshavardhanai25`)
- **Frontend (`frontend/`)**:
  - Amit Hipparagi (1BM25AI020) (`@amithipparagi1`)
  - Basavaraj Gadadi (1BM25AI035)

## Features

- **Full CRUD Management** for Customers, Vehicles, Technicians, Service Bookings, and Job Cards (non-deletable job cards, automatic technician availability sync).
- **Dual-Layer Form Validations** — Angular template-driven inline error messages + Jakarta Bean Validation (`@NotBlank`, `@Size`, `@Pattern`, `@Email`, `@Min`/`@Max`, `@DecimalMin`/`@DecimalMax`, `@Digits`) + cross-field date validation.
- **Parameterized Routing & Guard** — `/edit/:id` edit routes for all 5 modules, `/job-cards/:id` printable invoice view, `unsavedChangesGuard` (`CanDeactivateFn`), and a 404 wildcard page.
- **Analytics Dashboard & Charts** — Live `GET /api/dashboard/summary` powering a job card status bar chart, technician availability SVG donut chart, and labour revenue summary cards.
- **Printable GST Invoice** — `/job-cards/:id` displays customer, vehicle, technician, CGST (9%), SGST (9%), grand total, and print-ready layout.
- **CSV Export** — `GET /api/job-cards/export` downloads RFC-4180 escaped `job-cards.csv`.
- **Search & Status Filtering** across all list views, plus loading spinners, retry actions, and submit guards.
- **Interactive API Docs (Swagger UI)** at `http://localhost:8080/swagger-ui.html`.

## How It Works (Simple Architecture)

```text
Angular Frontend (port 4200)
   └── ApiService (HttpClient calls /api/...)
         └── Spring Boot Backend (port 8080)
               ├── Controller  (handles HTTP GET / POST / PUT / PATCH / DELETE)
               ├── Service     (checks validation, business rules & analytics)
               ├── Repository  (JPA queries to database)
               └── Domain      (Entity classes / tables)
```

### Folder Structure

- `src/main/java/com/vehicle/service/` — Spring Boot backend
  - `api/` — 6 REST controllers (`CustomerController`, `VehicleController`, `TechnicianController`, `BookingController`, `JobCardController`, `DashboardController`)
  - `api/dto/` — Validated Java record DTOs (`Requests`, `DashboardSummary`)
  - `service/` — Business logic, status transition rules, and dashboard analytics
  - `repository/` — Spring Data JPA interfaces
  - `domain/` — JPA entities (`Customer`, `Vehicle`, `Technician`, `ServiceBooking`, `JobCard`) and status enums
  - `exception/` — Clean JSON error responses (`GlobalExceptionHandler`)

- `database/` — MySQL `schema.sql` and `sample-data.sql`

- `frontend/src/app/` — Angular 19 frontend
  - `models/models.ts` — TypeScript interfaces matching backend entities and DTOs
  - `services/api.service.ts` — All typed HTTP calls in one file
  - `guards/unsaved-changes.guard.ts` — `CanDeactivateFn` guard for unsaved form edits
  - `pages/` — `home`, `customers`, `vehicles`, `technicians`, `bookings`, `job-cards`, `job-card-detail`, `not-found`

## How to Run Locally

### Prerequisites

Install the following software:

- Java JDK 17 or later
- Apache Maven 3.9 or later
- Node.js 22 LTS (recommended for Angular 19)
- npm
- Visual Studio Code (recommended)

### 1. Clone the Repository

```bash
git clone https://github.com/harshavardhanai25/Java-Skill-Lab-Vehicle-Service-Centre-Job-Card-Management-System.git

cd Java-Skill-Lab-Vehicle-Service-Centre-Job-Card-Management-System
```

Open the project folder in VS Code.

### 2. Start the Backend (Spring Boot)

Open the first terminal in VS Code.

Make sure you are in the root project directory (the directory containing `pom.xml`).

**Option A: Run with H2 in-memory database (Recommended for testing)**

No MySQL installation or configuration is required.

For Windows PowerShell:

```powershell
mvn "-Dspring-boot.run.profiles=test" spring-boot:run
```

For macOS/Linux:

```bash
mvn -Dspring-boot.run.profiles=test spring-boot:run
```

Wait until Spring Boot starts successfully.

You should see a message similar to:

```text
Tomcat started on port 8080
Started VehicleServiceApplication
```

Backend URL: `http://localhost:8080`  
Swagger UI: `http://localhost:8080/swagger-ui.html`

Keep this terminal running.

**Option B: Run with MySQL**

1. Install and start MySQL Server.
2. Create the required database (or let Hibernate auto-create `vehicle_service_db`).
3. Configure the database connection using the following environment variables:

```text
DB_URL
DB_USERNAME
DB_PASSWORD
```

4. Run the backend without the test profile:

```powershell
mvn spring-boot:run
```

The application will use the configured MySQL database.

### 3. Start the Frontend (Angular)

Open a second terminal in VS Code.

Navigate to the frontend folder:

```powershell
cd frontend
```

Install the required dependencies:

```powershell
npm install
```

Start the Angular development server:

```powershell
npm start
```

Wait until Angular finishes compiling.

Frontend URL: `http://localhost:4200`

Open this URL in your browser to access the application.

Keep this terminal running.

### 4. Run Tests & Production Build

```powershell
mvn test
cd frontend
npm run build
```

### 5. Important Notes

- Start the Spring Boot backend before using the frontend.
- Backend runs on port `8080`.
- Frontend runs on port `4200`.
- The Angular proxy configuration (`proxy.conf.json`) forwards `/api` requests to the Spring Boot backend.
- Both backend and frontend terminals must remain running while using the application.
- The H2 in-memory database is temporary. Data is lost when the backend stops or restarts.
- Use the MySQL configuration when persistent database storage is required.

## REST API Summary

| Resource | Endpoint | Operations |
| --- | --- | --- |
| Dashboard | `/api/dashboard/summary` | GET (counts, status maps, revenue totals, recent job cards) |
| Customers | `/api/customers` | GET, GET `/{id}`, POST, PUT `/{id}`, DELETE `/{id}` |
| Vehicles | `/api/vehicles` | GET, GET `/{id}`, POST, PUT `/{id}`, DELETE `/{id}` |
| Technicians | `/api/technicians` | GET, GET `/{id}`, POST, PUT `/{id}`, DELETE `/{id}` |
| Service Bookings | `/api/service-bookings` (alias `/api/bookings`) | GET, GET `/{id}`, POST, PUT `/{id}`, PATCH `/{id}/status`, DELETE `/{id}` |
| Job Cards | `/api/job-cards` | GET, GET `/{id}`, GET `/export` (CSV), POST, PUT `/{id}`, PATCH `/{id}/status` (cannot delete) |

## Technologies Used

- **Backend:** Java, Spring Boot 3.5.8, Spring Data JPA, Hibernate, Jakarta Validation, springdoc-openapi (Swagger UI)
- **Frontend:** Angular 19, TypeScript, HTML, CSS
- **Database:** MySQL, H2
- **Build Tool:** Maven
- **API Communication:** REST API, HTTP Client
