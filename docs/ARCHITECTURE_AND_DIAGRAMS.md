# CareWeave — Architecture, ER Diagram & User Flows

## 1. System Architecture Diagram

```mermaid
flowchart TB
    subgraph Client["Client Layer (Thymeleaf + Bootstrap 5 + Vanilla JS + STOMP)"]
        PublicUI["Public Pages (Landing, About, Login, Register, Join)"]
        FamilyUI["Family Caregiver Portal (Dashboard, Tasks, Availability, Requests, Journal)"]
        PatientUI["Patient Accessible Portal (One-Tap Help, Schedule, Care Confirm)"]
    end

    subgraph Security["Spring Security & Workspace Isolation Layer"]
        SecFilter["SecurityFilterChain (BCrypt + CSRF + Role Auth)"]
        WSAuth["WebSocketAuthChannelInterceptor (STOMP Family Membership Check)"]
        Isolation["WorkspaceSecurityService (Backend Family Isolation Enforcement)"]
    end

    subgraph Business["Spring Boot Service & Scheduler Layer"]
        AuthSvc["AuthAndWorkspaceService"]
        TaskSvc["CareTaskService"]
        AvailSvc["AvailabilityService"]
        ReqSvc["PatientRequestService"]
        JournalSvc["CareJournalService"]
        NotifSvc["NotificationService + SimpMessagingTemplate"]
        Scheduler["CareReminderAndEscalationScheduler (30s cycle)"]
        MailSvc["EmailInvitationService (Optional SMTP)"]
    end

    subgraph Data["Persistence Layer (Spring Data JPA / Hibernate)"]
        Repos["13 JPA Repositories"]
        MySQL[("MySQL 8 Database (careweave)")]
    end

    PublicUI --> SecFilter
    FamilyUI --> SecFilter
    PatientUI --> SecFilter
    FamilyUI <-->|"SockJS / STOMP"| WSAuth
    PatientUI <-->|"SockJS / STOMP"| WSAuth

    SecFilter --> Isolation
    Isolation --> AuthSvc
    Isolation --> TaskSvc
    Isolation --> AvailSvc
    Isolation --> ReqSvc
    Isolation --> JournalSvc
    Isolation --> NotifSvc

    Scheduler --> TaskSvc
    Scheduler --> ReqSvc
    Scheduler --> AvailSvc
    Scheduler --> NotifSvc
    AuthSvc --> MailSvc

    AuthSvc --> Repos
    TaskSvc --> Repos
    AvailSvc --> Repos
    ReqSvc --> Repos
    JournalSvc --> Repos
    NotifSvc --> Repos
    Repos --> MySQL
```

---

## 2. MySQL 8 Entity-Relationship (ER) Diagram

```mermaid
erDiagram
    USERS ||--o{ FAMILY_MEMBERS : joins
    FAMILIES ||--o{ FAMILY_MEMBERS : contains
    USERS ||--o{ FAMILIES : creates
    FAMILIES ||--|| PATIENTS : cares_for
    USERS ||--o| PATIENTS : linked_account
    FAMILIES ||--o{ CARE_TASKS : schedules
    PATIENTS ||--o{ CARE_TASKS : receives
    USERS ||--o{ CARE_TASKS : assigned_to
    CARE_TASKS ||--o{ TASK_HISTORY : audits
    FAMILIES ||--o{ AVAILABILITY : tracks
    USERS ||--o{ AVAILABILITY : updates
    AVAILABILITY ||--o{ AVAILABILITY_SLOTS : defines
    FAMILIES ||--o{ PATIENT_REQUESTS : receives
    PATIENTS ||--o{ PATIENT_REQUESTS : initiates
    FAMILIES ||--o{ CARE_JOURNAL : records
    PATIENTS ||--o{ CARE_JOURNAL : documents
    FAMILIES ||--o{ NOTIFICATIONS : delivers
    USERS ||--o{ NOTIFICATIONS : receives
    FAMILIES ||--o{ ESCALATION_LOGS : logs
    CARE_TASKS ||--o{ ESCALATION_LOGS : triggers
    PATIENT_REQUESTS ||--o{ ESCALATION_LOGS : triggers
    FAMILIES ||--o{ FAMILY_INVITATIONS : issues

    USERS {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        varchar role
        boolean active
    }
    FAMILIES {
        bigint id PK
        varchar family_name
        varchar invite_code UK
        int reminder_minutes_before
        int overdue_grace_minutes
        int request_escalation_minutes
    }
    FAMILY_MEMBERS {
        bigint id PK
        bigint family_id FK
        bigint user_id FK
        varchar member_role
        boolean is_primary_contact
        boolean active
    }
    PATIENTS {
        bigint id PK
        bigint family_id FK
        bigint user_id FK
        varchar full_name
        varchar primary_condition
        text care_instructions
    }
    CARE_TASKS {
        bigint id PK
        bigint family_id FK
        bigint patient_id FK
        bigint assigned_caregiver_id FK
        varchar title
        varchar category
        varchar priority
        boolean critical_task
        varchar status
        boolean caregiver_confirmed
        boolean patient_confirmed
    }
```

---

## 3. Database Relationship Documentation

1. **Workspace Isolation Root (`families` & `family_members`)**: Every operational entity (`patients`, `care_tasks`, `availability`, `availability_slots`, `patient_requests`, `notifications`, `care_journal`, `task_history`, `escalation_logs`, `family_invitations`) carries a non-null `family_id` foreign key referencing `families(id)`. All repository reads filter by `family_id` after `WorkspaceSecurityService` verifies active membership in `family_members`.
2. **Users & Multi-Role Membership (`users` -> `family_members`)**: A `user` has a primary `role` (`FAMILY_ADMIN`, `FAMILY_MEMBER`, `PATIENT`) and a unique `(family_id, user_id)` pair in `family_members`.
3. **Dual Confirmation & Audit (`care_tasks` -> `task_history`)**: `care_tasks` tracks `caregiver_confirmed` and `patient_confirmed` independently. Every mutation appends an immutable row to `task_history`.
4. **Availability Routing (`availability` -> `availability_slots`)**: Each caregiver maintains one live `availability` row per workspace (`AVAILABLE`, `BUSY`, `SLEEPING`, `OFFLINE`) plus recurring weekly shift windows in `availability_slots`.
5. **Escalation Ledger (`escalation_logs`)**: Links to either `care_task_id` or `patient_request_id` (`source_type`), tracking whether human follow-up resolved the overdue item.

---

## 4. Core User Flow Diagrams

### 4.1 Caregiver Task Lifecycle & Smart Escalation Flow

```mermaid
flowchart LR
    A["Create Task (Assigned or Unclaimed)"] --> B{"15 mins before due?"}
    B -->|Yes| C["Send Upcoming Reminder"]
    C --> D{"Completed before due + grace?"}
    D -->|Yes| E["Caregiver Active Confirmation -> COMPLETED"]
    E --> F["Care Journal Entry + WebSocket Refresh"]
    E --> G["Patient Confirms Care Received"]
    D -->|No| H["Status = OVERDUE (Neutral Follow-Up Alert)"]
    H --> I{"Critical Task?"}
    I -->|Yes| J["Status = ESCALATED + EscalationLog + Alert All Caregivers"]
    J --> K["Another Caregiver Claims & Completes -> Escalation Resolved"]
```

### 4.2 Patient One-Tap Request Routing Flow

```mermaid
flowchart LR
    P["Patient Taps Help Button"] --> Q{"Category = EMERGENCY?"}
    Q -->|Yes| R["Status = ESCALATED + Alert ALL Caregivers + Safety Notice"]
    Q -->|No| S{"Available Caregivers?"}
    S -->|Yes| T["Route to Available Caregiver (ROUTED)"]
    S -->|No| U["Status = AWAITING_ASSISTANCE + Notify Family"]
    T --> V{"Accepted before timeout?"}
    V -->|No| W["Scheduler Escalates to All Caregivers"]
    V -->|Yes| X["Caregiver Accepts -> Resolves -> Logged to Care Journal"]
```
