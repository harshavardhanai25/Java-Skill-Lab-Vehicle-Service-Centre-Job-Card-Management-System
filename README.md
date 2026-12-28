# Vehicle Service Centre Job Card Management System

A simple full-stack college project built using **Java Spring Boot 3.5.8** (backend) and **Angular 19** (frontend).

## Team

- **Backend (`src/`, `database/`)**: Harsha Vardhan Reddy B (1BM25AI034) (`@harshavardhanai25`)
- **Frontend (`frontend/`)**:
  - Amit Hipparagi (1BM25AI020) (`@amithipparagi1`)
  - Basavaraj Gadadi (1BM25AI035)

## How It Works (Simple Architecture)

```text
Angular Frontend (port 4200)
   └── ApiService (HttpClient calls /api/...)
         └── Spring Boot Backend (port 8080)
               ├── Controller  (handles HTTP GET / POST / PUT / PATCH / DELETE)
               ├── Service     (checks validation & business rules)
               ├── Repository  (JPA queries to database)
               └── Domain      (Entity classes / tables)
```

### Folder Structure

- `src/main/java/com/vehicle/service/` — Spring Boot backend
  - `api/` — 5 REST controllers (`CustomerController`, `VehicleController`, `TechnicianController`, `BookingController`, `JobCardController`)
  - `service/` — Business logic and status transition rules
  - `repository/` — Spring Data JPA interfaces
  - `domain/` — JPA entities (`Customer`, `Vehicle`, `Technician`, `ServiceBooking`, `JobCard`) and status enums
  - `exception/` — Clean JSON error responses (`GlobalExceptionHandler`)

- `database/` — MySQL `schema.sql` and `sample-data.sql`

- `frontend/src/app/` — Angular 19 frontend
  - `models/models.ts` — TypeScript interfaces matching backend entities
  - `services/api.service.ts` — All HTTP calls in one file
  - `pages/` — 6 pages: `home`, `customers`, `vehicles`, `technicians`, `bookings`, `job-cards`

## How to Run Locally

### Prerequisites

Install the following software:

- Java JDK 17 or later
- Apache Maven 3.9 or later
- Node.js 22 LTS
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

Backend URL:

`http://localhost:8080`

Keep this terminal running.

**Option B: Run with MySQL**

1. Install and start MySQL Server.
2. Create the required database.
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

Frontend URL:

`http://localhost:4200`

Open this URL in your browser to access the application.

Keep this terminal running.

### 4. Important Notes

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
| Customers | `/api/customers` | GET, POST, PUT, DELETE |
| Vehicles | `/api/vehicles` | GET, POST, PUT, DELETE |
| Technicians | `/api/technicians` | GET, POST, PUT, DELETE |
| Service Bookings | `/api/service-bookings` | GET, POST, PUT, PATCH `/{id}/status`, DELETE |
| Job Cards | `/api/job-cards` | GET, POST, PUT, PATCH `/{id}/status` (cannot delete) |

## Technologies Used

- **Backend:** Java, Spring Boot, Spring Data JPA, Hibernate
- **Frontend:** Angular, TypeScript, HTML, CSS
- **Database:** MySQL, H2
- **Build Tool:** Maven
- **API Communication:** REST API, HTTP Client

