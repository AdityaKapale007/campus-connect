# CampusConnect

**One Campus. One Platform. Endless Possibilities.**

CampusConnect is a full-stack College Management and Student Community Platform built with **Java 21 LTS, Spring Boot 3.4.5, Spring Security (BCrypt + JWT), Spring Data JPA, MySQL 8, Bootstrap 5, Chart.js, and Leaflet**.

## Key Features

- **Public Website (10 pages):** Home, About, Features, Contact Us, Login, Faculty Login, Student Registration, Forgot Password, Privacy Policy, and Terms & Conditions.
- **Role-Based Dashboards:**
  - **Student Dashboard (20+ modules):** Attendance + Target Calculator, Timetable, Study Materials, Assignments, Examinations, Announcements, Events + QR Check-in + Certificates, Community (Posts/Polls/Comments/Likes), Marketplace, Lost & Found, Campus Map, Clubs & Sports, Library, Placements, AI Assistant, Messaging, Notifications, Support Tickets, Profile & Settings.
  - **Faculty Dashboard (15 modules):** Assigned Subjects, Attendance Marking & Reports, Study Material Upload/Edit/Delete, Assignment Creation/Edit/Grading, Examinations, Timetable Management, Announcements, Events, Student Queries & Messages.
  - **Administrator Dashboard (22+ modules):** Full CRUD (Create, Edit, Delete) for Students, Faculty, Departments, Courses, Subjects, Classes, Timetable, Attendance, Study Materials, Assignments, Announcements, Events, Campus Locations, Library, Placements, Moderation Queue, Complaints, Reports/Analytics, System Settings, and Audit Logs.
- **Normalized MySQL 8 Schema (`campusconnect_db`):** 40+ relational tables in [`database/schema-mysql.sql`](database/schema-mysql.sql).
- **Interactive API Docs:** Swagger UI at `/swagger-ui.html`.
- **Honest AI Integration:** Connects to any OpenAI-compatible endpoint when `AI_API_KEY` is configured; displays a clear configuration notice when unset.

## Prerequisites

- Java 21 LTS (or Java 17+)
- Apache Maven 3.9+ (or IntelliJ IDEA bundled Maven)
- MySQL 8.0+ (for production deployment) or Docker Compose

## Production Deployment (MySQL 8)

1. **Create the database schema:**
   ```sql
   SOURCE database/schema-mysql.sql;
   ```

2. **Configure environment variables** (see [`.env.example`](.env.example) — never commit `.env`):
   ```powershell
   $env:SPRING_PROFILES_ACTIVE = "mysql"
   $env:DB_URL = "jdbc:mysql://localhost:3306/campusconnect_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
   $env:DB_USERNAME = "campusconnect"
   $env:DB_PASSWORD = "your_strong_db_password"
   $env:JWT_SECRET = "your_random_32_plus_char_secret"
   $env:ADMIN_EMAIL = "admin@yourcollege.edu"
   $env:ADMIN_PASSWORD = "your_strong_admin_password"
   $env:ADMIN_NAME = "System Administrator"
   ```
   > On first launch, `BootstrapAdminRunner` creates the initial `ADMIN` account using `ADMIN_EMAIL` and `ADMIN_PASSWORD`. No demo data or hardcoded passwords are shipped.

3. **Build & Run:**
   ```powershell
   mvn clean package -DskipTests
   java -jar target/campusconnect-1.0.0.jar
   ```

## Local Persistent Mode (No MySQL Required)

Uses a persistent file-backed H2 database (`./data/campusconnect_db.mv.db`) in MySQL compatibility mode with zero demo data seeded:

```powershell
$env:SPRING_PROFILES_ACTIVE = "demo"
$env:ADMIN_EMAIL = "admin@yourcollege.edu"
$env:ADMIN_PASSWORD = "YourStrongPassword123!"
java -jar target/campusconnect-1.0.0.jar
```

Open **http://localhost:8080**. All added/edited data persists across server restarts.

## Docker Compose Deployment

```bash
cp .env.example .env
# Edit .env with real strong passwords & JWT_SECRET
docker compose up --build -d
```

## Optional AI Assistant Configuration

```powershell
$env:AI_API_KEY = "your_api_key"
$env:AI_API_URL = "https://api.openai.com/v1/chat/completions"
$env:AI_MODEL = "gpt-4o-mini"
```

## Testing

```powershell
mvn test
```

See [docs/TESTING_REPORT.md](docs/TESTING_REPORT.md) for automated test results.

## Documentation

- [Project Report (Abstract, Architecture, ER / Use Case / DFD Diagrams)](docs/PROJECT_REPORT.md)
- [REST API Documentation](docs/API_DOCUMENTATION.md)
- [Testing Report](docs/TESTING_REPORT.md)
- [Development Progress](DEVELOPMENT_PROGRESS.md)
