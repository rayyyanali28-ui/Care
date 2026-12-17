# CareWeave — Collaborative Post-Hospitalization Care Coordination

**Tagline:** *Care is shared. Responsibility is clear.*

CareWeave is a full-stack Spring Boot + Thymeleaf + MySQL 8 healthcare coordination platform built for families supporting a loved one recovering at home after hospital discharge. Instead of simple reminder lists, CareWeave establishes **explicit task ownership**, **live caregiver availability**, **dual completion confirmation**, **one-tap patient help requests**, **smart reminders & escalation**, and **real-time WebSocket updates**.

---

## 1. Technology Stack

- **Backend:** Java 21, Spring Boot 3.5.14, Spring MVC, Spring Security 6, Spring Data JPA (Hibernate), Spring WebSocket (STOMP + SockJS), Spring Scheduler, Bean Validation, BCrypt, Lombok
- **Frontend:** Thymeleaf, HTML5, CSS3 (Forest Green `#244C3B` &times; Sand Beige `#F1E8D8` Design System), Bootstrap 5, Vanilla JavaScript, Lucide Icons, Manrope & Inter typography
- **Database:** MySQL 8.0+ (MySQL Workbench compatible; H2 MySQL-mode for automated test suite)
- **Build Tool:** Apache Maven (`3.10.2` wrapper included)

---

## 2. Project Structure

```text
Care/
├── database/
│   ├── schema.sql                  # Complete MySQL 8 schema (13 tables, FKs, indexes)
│   └── data.sql                    # Sample MySQL seed data
├── docs/
│   ├── ARCHITECTURE_AND_DIAGRAMS.md # System architecture, ER diagram, user flows
│   └── TESTING_REPORT.md           # Functional & security testing report
├── src/main/java/com/careweave/
│   ├── config/                     # DemoDataInitializer
│   ├── controller/                 # Public, Auth, Workspace, Family, Patient, Error, API
│   ├── dto/                        # Form & WebSocket DTOs with Bean Validation
│   ├── entity/                     # JPA Entities & enums/
│   ├── exception/                  # GlobalExceptionHandler & custom exceptions
│   ├── repository/                 # Family-isolated Spring Data JPA repositories
│   ├── scheduler/                  # CareReminderAndEscalationScheduler
│   ├── security/                   # Spring Security, BCrypt, WorkspaceSecurityService
│   ├── service/                    # Business logic services
│   ├── util/                       # InviteCodeGenerator
│   └── websocket/                  # WebSocketConfig & WebSocketAuthChannelInterceptor
├── src/main/resources/
│   ├── static/css/careweave.css    # Official Forest Green × Sand Beige design system
│   ├── static/js/careweave.js      # Sidebar, clipboard, STOMP WebSocket client
│   ├── static/images/              # Custom SVG brand mark & hero illustration
│   ├── templates/                  # Public, auth/, family/, patient/, fragments/, error/
│   └── application.properties      # Environment-variable-ready MySQL 8 configuration
└── src/test/java/com/careweave/    # End-to-end workflow & security isolation tests
```

---

## 3. MySQL 8 Configuration Guide

CareWeave uses environment variables with safe local placeholders in `src/main/resources/application.properties`:

```properties
spring.datasource.url=${CAREWEAVE_DB_URL:jdbc:mysql://localhost:3306/careweave?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata}
spring.datasource.username=${CAREWEAVE_DB_USER:root}
spring.datasource.password=${CAREWEAVE_DB_PASSWORD:CHANGE_ME_MYSQL_PASSWORD}
```

### Option A: Automatic Setup via Spring Boot
1. Ensure **MySQL Server 8.0** is running on port `3306`.
2. Set your MySQL credentials as environment variables (PowerShell example):
   ```powershell
   $env:CAREWEAVE_DB_USER = "root"
   $env:CAREWEAVE_DB_PASSWORD = "your_mysql_password"
   ```
3. Run the application — Hibernate creates the tables automatically (`ddl-auto=update`), and `DemoDataInitializer` seeds the demo workspace on first launch.

### Option B: Manual Setup via MySQL Workbench
1. Open **MySQL Workbench** and connect to your local MySQL 8 instance.
2. Open and execute `database/schema.sql` to create the `careweave` database and all 13 tables.
3. Optionally execute `database/data.sql` to load sample records (or let `DemoDataInitializer` populate them on startup).

### Optional Email Invitations (SMTP)
To enable live email sending when inviting family members, set:
- `MAIL_HOST` (e.g., `smtp.gmail.com`)
- `MAIL_PORT` (`587`)
- `MAIL_USERNAME`
- `MAIL_PASSWORD`

If SMTP is not configured, CareWeave still records invitations and displays the shareable family invitation code.

---

## 4. Running & Testing CareWeave

### Run Automated Test Suite
```powershell
.\mvnw.cmd test
```

### Run the Web Application
```powershell
$env:CAREWEAVE_DB_PASSWORD = "your_mysql_password"
.\mvnw.cmd spring-boot:run
```
Then open: `http://localhost:8080`

---

## 5. Demonstration Accounts

All demonstration accounts use password: **`CareWeave@2026`**

| Role | Name | Email | Workspace | Invite Code |
|---|---|---|---|---|
| **Family Admin / Caregiver** | Ananya Kulkarni | `ananya@careweave.demo` | Kulkarni Family Care | `CW-CARE-2026` |
| **Family Member** | Rohan Kulkarni | `rohan@careweave.demo` | Kulkarni Family Care | `CW-CARE-2026` |
| **Family Member** | Meera Kulkarni | `meera@careweave.demo` | Kulkarni Family Care | `CW-CARE-2026` |
| **Patient** | Rajesh Kulkarni | `rajesh@careweave.demo` | Kulkarni Family Care | `CW-CARE-2026` |
| **Isolated Family Admin** | Vikram Deshmukh | `vikram@careweave.demo` | Deshmukh Family Care | `CW-DESH-2026` |
