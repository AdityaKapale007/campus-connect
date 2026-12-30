# CampusConnect — Project Report

## 1. Abstract
CampusConnect is a full-stack, role-based College Management and Student Community Platform designed to modernize academic workflows and campus engagement. Built on Java 21, Spring Boot 3.4, Spring Security (BCrypt + JWT), Spring Data JPA, MySQL 8, Bootstrap 5, Chart.js, and Leaflet, it replaces fragmented spreadsheets and messaging groups with a secure, centralized web portal serving Students, Faculty, and Administrators.

## 2. Problem Statement
Educational institutions often rely on disconnected tools for attendance tracking, assignment distribution, event registration, library cataloging, placement notices, and student communication. This fragmentation causes missed deadlines, delayed shortage alerts, manual errors, poor visibility for administrators, and unsafe peer-to-peer marketplace exchanges.

## 3. Objectives
- Unify academic operations (attendance, timetable, materials, assignments, exams) inside one portal.
- Enforce strict role-based security using Spring Security, BCrypt hashing, and JWT authentication.
- Provide actionable analytics (attendance target calculator, shortage alerts, subject/department charts).
- Foster campus engagement via events with ZXing QR check-in, community polls, clubs, sports, marketplace, and lost & found.
- Support startup-ready scalability through layered REST APIs, DTOs, audit logging, and Docker deployment.

## 4. Scope
- **Public Website:** 10 informational and authentication pages.
- **Student Portal:** 20 integrated modules.
- **Faculty Portal:** 15 teaching, evaluation, and communication modules.
- **Administrator Portal:** 22 governance, master data, moderation, and analytics modules.
- **Out of scope for v1:** Live online payment gateways (marketplace uses safe contact-based exchange), live SMTP delivery (demo reset token shown locally with clear note), real campus GPS surveys (demo pins clearly labeled).

## 5. Software & Hardware Requirements
- **Software:** Java 21 LTS (or 17+), Maven 3.9+, MySQL 8.0+, Modern Browser (Chrome/Edge/Firefox), Git, Postman.
- **Hardware (Minimum):** Dual-core CPU, 4 GB RAM, 5 GB free disk space.
- **Hardware (Recommended):** Quad-core CPU, 8+ GB RAM, SSD.

## 6. Technology Stack
- **Backend:** Java 21, Spring Boot 3.4.5, Spring MVC, Spring Security, Spring Data JPA, Hibernate, JJWT, ZXing QR, SpringDoc OpenAPI.
- **Database:** MySQL 8 (`campusconnect_db`), H2 (`MODE=MySQL`) for zero-setup demo and automated testing.
- **Frontend:** HTML5, CSS3, Vanilla ES6 JavaScript, Bootstrap 5.3, Bootstrap Icons, Chart.js 4.4, Leaflet 1.9.4 + OpenStreetMap.

## 7. System Architecture
```mermaid
flowchart LR
    UI["Browser UI (HTML5 / Bootstrap 5 / Chart.js / Leaflet)"]
    SEC["Spring Security + JWT Filter + RBAC"]
    CTRL["REST Controllers (/api/v1/**)"]
    SVC["Service Layer (Business Logic & Validation)"]
    REPO["Spring Data JPA Repositories"]
    DB[("MySQL 8 (campusconnect_db)")]
    FS["Secure Local File Storage"]
    AI["Optional AI Provider API"]

    UI -->|HTTPS / JSON + Bearer JWT| SEC --> CTRL --> SVC
    SVC --> REPO --> DB
    SVC --> FS
    SVC -.->|Only if AI_API_KEY set| AI
```

## 8. Database ER Diagram (Core Academic & Campus Entities)
```mermaid
erDiagram
    USERS ||--o| STUDENTS : "has profile"
    USERS ||--o| FACULTY : "has profile"
    USERS ||--o| ADMINISTRATORS : "has profile"
    DEPARTMENTS ||--o{ COURSES : offers
    COURSES ||--o{ CLASSES : contains
    DEPARTMENTS ||--o{ SUBJECTS : owns
    FACULTY ||--o{ SUBJECTS : teaches
    STUDENTS ||--o{ ENROLLMENTS : enrolls
    SUBJECTS ||--o{ ENROLLMENTS : includes
    STUDENTS ||--o{ ATTENDANCE : logs
    SUBJECTS ||--o{ ATTENDANCE : tracks
    SUBJECTS ||--o{ STUDY_MATERIALS : provides
    SUBJECTS ||--o{ ASSIGNMENTS : assigns
    ASSIGNMENTS ||--o{ ASSIGNMENT_SUBMISSIONS : receives
    STUDENTS ||--o{ ASSIGNMENT_SUBMISSIONS : submits
    EVENTS ||--o{ EVENT_REGISTRATIONS : accepts
    USERS ||--o{ EVENT_REGISTRATIONS : registers
    USERS ||--o{ POSTS : writes
    POSTS ||--o{ COMMENTS : has
    POSTS ||--o{ LIKES : receives
    BOOKS ||--o{ BOOK_ISSUES : tracks
    PLACEMENT_OPPORTUNITIES ||--o{ JOB_APPLICATIONS : collects
```

## 9. Use Case Diagram
```mermaid
flowchart LR
    S["Student"]
    F["Faculty"]
    A["Administrator"]

    S --> UC1["View Attendance & Calculator"]
    S --> UC2["Submit Assignments & Download Notes"]
    S --> UC3["Register Events & Get QR Pass"]
    S --> UC4["Use Community, Marketplace, Lost & Found"]
    S --> UC5["Apply for Placements & Reserve Books"]

    F --> UC6["Mark Attendance & View Reports"]
    F --> UC7["Upload Materials & Grade Assignments"]
    F --> UC8["Publish Notices & Manage Timetable"]

    A --> UC9["Manage Users, Depts, Courses, Subjects"]
    A --> UC10["Moderate Reports & Review Claims"]
    A --> UC11["Manage Library, Placements & Audit Logs"]
```

## 10. Data Flow Diagram (Level 1 — Academic Workflow)
```mermaid
flowchart TD
    Student([Student]) -->|Login Credentials| Auth[Authentication Process]
    Auth -->|BCrypt Verify + Issue JWT| Student
    Faculty([Faculty]) -->|Mark Attendance| AttProc[Attendance Engine]
    AttProc -->|Store Records| AttDB[(attendance table)]
    AttProc -->|If ABSENT| Notif[Notification Service]
    Notif -->|Alert| Student
    Student -->|Request Summary / Calculator| AttProc
    AttProc -->|Percentage + Classes Needed| Student
```

## 11. Future Scope
- Live SMTP email verification and password reset delivery.
- WebSocket real-time chat & push notifications.
- Payment gateway integration (Razorpay/Stripe) for event fees & verified marketplace escrow.
- Mobile apps (Flutter / React Native) consuming the existing `/api/v1/**` REST APIs.
- AI RAG indexing uploaded syllabus PDFs and study notes.
