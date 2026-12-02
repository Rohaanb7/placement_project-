# Meeting Scheduling Management System (FSD-19) — Complete Project Documentation

## 1. Project Overview

The **Meeting Scheduling Management System** is a full-stack web application built for **Assignment FSD-19**. It enables **Organizers** to create meetings and assign participants while allowing **Participants** to view meetings they are invited to.

The core requirement enforced by the system is **real-time participant conflict prevention**:
- **A participant cannot be scheduled for overlapping meetings.**
- Any scheduling or participant-assignment request that creates a time conflict on the same date is rejected with **HTTP `409 Conflict`**.
- All users, meetings, and participant assignments persist in **MongoDB** (no in-memory or hardcoded storage).

---

## 2. Tech Stack

| Layer | Technology / Library | Version / Notes |
| :--- | :--- | :--- |
| **Language** | Java | 17 |
| **Backend Framework** | Spring Boot | 4.2.0 (`spring-boot-starter-webmvc`) |
| **Security & Auth** | Spring Security + JJWT | `io.jsonwebtoken:jjwt-*` 0.12.6, BCrypt |
| **Validation** | Spring Boot Validation | `spring-boot-starter-validation` (Jakarta Validation) |
| **Database** | MongoDB + Spring Data MongoDB | `spring-boot-starter-data-mongodb` |
| **Utilities** | Lombok | Annotation processing for models/services |
| **Frontend** | HTML5, CSS3, Vanilla JavaScript | Served on `http://localhost:8080` or static host |
| **Testing** | JUnit 5, Mockito, Spring Boot Test | `MeetingSchedulerApplicationTests`, `MeetingServiceTest` |

---

## 3. Folder Structure

```text
meeting-scheduler/
├── .env.example                        # Environment variable template (safe to commit)
├── .gitignore                          # Ignores .env, target/, IDE files
├── pom.xml                             # Maven dependencies and build plugins
├── README.md                           # Quick-start and submission overview
├── docs/
│   └── PROJECT_DOCUMENTATION.md        # Complete technical documentation
├── frontend/
│   ├── index.html                      # Login page
│   ├── register.html                   # Registration page (ORGANIZER / PARTICIPANT)
│   ├── organizer.html                  # Organizer dashboard (create, assign, view all)
│   ├── participant.html                # Participant dashboard (view invited meetings)
│   ├── css/
│   │   └── styles.css                  # Shared responsive UI styling
│   └── js/
│       ├── config.js                   # Dynamic API base URL (/api on :8080 or external URL)
│       └── auth.js                     # JWT storage, role guards, fetch wrapper, alerts
└── src/
    ├── main/
    │   ├── java/com/example/meeting_scheduler/
    │   │   ├── MeetingSchedulerApplication.java
    │   │   ├── config/
    │   │   │   └── SecurityConfig.java
    │   │   ├── controller/
    │   │   │   ├── AuthController.java
    │   │   │   ├── MeetingController.java
    │   │   │   └── UserController.java
    │   │   ├── dto/
    │   │   │   ├── AssignParticipantsRequest.java
    │   │   │   ├── AuthResponse.java
    │   │   │   ├── CreateMeetingRequest.java
    │   │   │   ├── LoginRequest.java
    │   │   │   ├── MeetingResponse.java
    │   │   │   ├── ParticipantSummary.java
    │   │   │   └── RegisterRequest.java
    │   │   ├── exception/
    │   │   │   ├── GlobalExceptionHandler.java
    │   │   │   ├── ResourceNotFoundException.java
    │   │   │   └── SchedulingConflictException.java
    │   │   ├── model/
    │   │   │   ├── Meeting.java
    │   │   │   ├── MeetingParticipant.java
    │   │   │   ├── Role.java
    │   │   │   └── User.java
    │   │   ├── repository/
    │   │   │   ├── MeetingParticipantRepository.java
    │   │   │   ├── MeetingRepository.java
    │   │   │   └── UserRepository.java
    │   │   ├── security/
    │   │   │   ├── CustomUserDetailsService.java
    │   │   │   ├── JwtAuthenticationFilter.java
    │   │   │   └── JwtService.java
    │   │   └── service/
    │   │       ├── AuthService.java
    │   │       └── MeetingService.java
    │   └── resources/
    │       └── application.properties
    └── test/
        └── java/com/example/meeting_scheduler/
            ├── MeetingSchedulerApplicationTests.java
            └── service/
                └── MeetingServiceTest.java
```

---

## 4. System Architecture & Request Flow

```text
Browser (frontend/*.html)
   │  Authorization: Bearer <JWT>
   ▼
JwtAuthenticationFilter (OncePerRequestFilter)
   │  Extracts email, validates JWT signature & expiration, loads UserDetails
   ▼
SecurityConfig (Stateless Session + URL & @PreAuthorize RBAC)
   │  Enforces ROLE_ORGANIZER / ROLE_PARTICIPANT
   ▼
Controllers (AuthController, MeetingController, UserController)
   │  Validates request DTOs (@Valid)
   ▼
Services (AuthService, MeetingService)
   │  Business logic + overlap conflict detection
   ▼
MongoRepository Interfaces (UserRepository, MeetingRepository, MeetingParticipantRepository)
   │
   ▼
MongoDB Atlas / Local MongoDB (users, meetings, meeting_participants)
```

---

## 5. Database Collections (MongoDB)

### 5.1 `users` (`User.java`)
| Field | Type | Constraints / Notes |
| :--- | :--- | :--- |
| `id` (`_id`) | `String` | Auto-generated MongoDB ObjectId |
| `name` | `String` | Full name of the user |
| `email` | `String` | `@Indexed(unique = true)`, stored lowercased |
| `password` | `String` | BCrypt-hashed password |
| `role` | `Role` | `ORGANIZER` or `PARTICIPANT` |

### 5.2 `meetings` (`Meeting.java`)
| Field | Type | Constraints / Notes |
| :--- | :--- | :--- |
| `id` (`_id`) | `String` | Auto-generated MongoDB ObjectId |
| `title` | `String` | Meeting title |
| `description` | `String` | Optional agenda / description |
| `meetingDate` | `LocalDate` | Date of the meeting |
| `startTime` | `LocalTime` | Meeting start time |
| `endTime` | `LocalTime` | Meeting end time (must be after `startTime`) |
| `organizerId` | `String` | ID of the creating `ORGANIZER` |
| `organizerName` | `String` | Display name of the organizer |
| `participantIds` | `List<String>` | IDs of assigned participants |

### 5.3 `meeting_participants` (`MeetingParticipant.java`)
Unique compound index: `{'meetingId': 1, 'participantId': 1}` (`unique = true`).

| Field | Type | Constraints / Notes |
| :--- | :--- | :--- |
| `id` (`_id`) | `String` | Auto-generated MongoDB ObjectId |
| `meetingId` | `String` | `@Indexed` reference to `meetings._id` |
| `meetingTitle` | `String` | Cached meeting title for clear conflict error messages |
| `participantId` | `String` | `@Indexed` reference to `users._id` |
| `meetingDate` | `LocalDate` | Meeting date (used for same-day conflict lookup) |
| `startTime` | `LocalTime` | Meeting start time |
| `endTime` | `LocalTime` | Meeting end time |
| `assignedAt` | `LocalDateTime` | Timestamp when assignment was persisted |

---

## 6. Authentication, JWT & Role-Based Access Control (RBAC)

1. **Password Hashing**: `AuthService` hashes passwords with `BCryptPasswordEncoder` before saving to `users`.
2. **JWT Generation (`JwtService`)**:
   - Derives a 256-bit HMAC key via SHA-256 of `app.jwt.secret` (`JWT_SECRET`).
   - Embeds `sub` (email), `role`, `userId`, `name`, `iat`, and `exp` (`JWT_EXPIRATION_MS`, default 24 hours).
3. **JWT Validation (`JwtAuthenticationFilter`)**:
   - Reads `Authorization: Bearer <token>` on every request.
   - Verifies signature and expiration, then populates `SecurityContextHolder` with `ROLE_ORGANIZER` or `ROLE_PARTICIPANT`.
4. **Access Control (`SecurityConfig` + `@PreAuthorize`)**:
   - Public routes: `/api/auth/**` and static frontend assets (`/`, `/index.html`, `/register.html`, `/organizer.html`, `/participant.html`, `/css/**`, `/js/**`).
   - `ORGANIZER` only: `POST /api/meetings`, `POST /api/meetings/{id}/participants`, `GET /api/meetings`, `GET /api/users/participants`.
   - `PARTICIPANT` only: `GET /api/meetings/my`.
   - Unauthenticated requests receive `401 Unauthorized`; wrong-role requests receive `403 Forbidden`.

---

## 7. Critical Business Rule: Overlap Conflict Detection

Implemented in `MeetingService.validateParticipantsAndConflicts`:

1. **Valid Time Range**: When creating a meeting, `request.startTime().isBefore(request.endTime())` is enforced; otherwise `IllegalArgumentException` (`400 Bad Request`) is thrown.
2. **Role Verification**: Every assigned user ID must exist in `users` and have `role == Role.PARTICIPANT`.
3. **Pre-Save Validation**: When creating a meeting with `participantIds`, all participants and conflicts are validated **before** inserting the meeting document into MongoDB, preventing partial writes on failure.
4. **Overlap Formula**:
   - Queries `meetingParticipantRepository.findByParticipantIdAndMeetingDate(participantId, meetingDate)`.
   - Two time intervals `[S1, E1)` and `[S2, E2)` overlap if and only if:
     ```text
     existing.startTime < newEndTime  AND  existing.endTime > newStartTime
     ```
   - Back-to-back meetings (e.g., `10:00–11:00` and `11:00–12:00`) are **allowed** because `11:00 > 11:00` is false.
   - Any overlap throws `SchedulingConflictException`, handled by `GlobalExceptionHandler` as **HTTP `409 Conflict`** with a descriptive message naming the participant and conflicting meeting.

---

## 8. REST API Reference

### 8.1 Authentication (`/api/auth`)

#### `POST /api/auth/register` (Public)
- **Request**:
  ```json
  {
    "name": "Alice Smith",
    "email": "alice@example.com",
    "password": "password123",
    "role": "PARTICIPANT"
  }
  ```
- **Response (`201 Created`)**:
  ```json
  {
    "token": "<jwt-token>",
    "id": "674d...",
    "name": "Alice Smith",
    "email": "alice@example.com",
    "role": "PARTICIPANT"
  }
  ```

#### `POST /api/auth/login` (Public)
- **Request**:
  ```json
  {
    "email": "alice@example.com",
    "password": "password123"
  }
  ```
- **Response (`200 OK`)**: Same `AuthResponse` JSON containing `token`, `id`, `name`, `email`, and `role`.

---

### 8.2 Users (`/api/users`)

#### `GET /api/users/participants` (`ORGANIZER` only)
- **Response (`200 OK`)**: Array of `{ "id", "name", "email" }` for all users with role `PARTICIPANT`.

---

### 8.3 Meetings (`/api/meetings`)

#### `POST /api/meetings` (`ORGANIZER` only)
- **Request**:
  ```json
  {
    "title": "Sprint Planning",
    "description": "Q1 backlog review",
    "meetingDate": "2026-12-10",
    "startTime": "10:00",
    "endTime": "11:00",
    "participantIds": ["674d..."]
  }
  ```
- **Responses**:
  - `201 Created`: `MeetingResponse` with `participants` list.
  - `400 Bad Request`: Validation error or `endTime <= startTime`.
  - `409 Conflict`: A selected participant already has an overlapping meeting.

#### `POST /api/meetings/{id}/participants` (`ORGANIZER` only)
- **Request**:
  ```json
  {
    "participantIds": ["674d..."]
  }
  ```
- **Responses**:
  - `200 OK`: Updated `MeetingResponse`.
  - `409 Conflict`: Participant has an overlapping meeting on the same date.

#### `GET /api/meetings` (`ORGANIZER` only)
- **Response (`200 OK`)**: All scheduled meetings sorted by `meetingDate` and `startTime`, including organizer info and assigned participants.

#### `GET /api/meetings/my` (`PARTICIPANT` only)
- **Response (`200 OK`)**: Meetings assigned to the currently authenticated participant, fetched from `meeting_participants` and `meetings`.

---

## 9. Frontend Pages & Role Guards

- **`frontend/index.html` (Login)**: Authenticates via `POST /api/auth/login`, saves token + user info in `localStorage` (`ms_auth`), and routes to `organizer.html` or `participant.html`.
- **`frontend/register.html` (Register)**: Registers `ORGANIZER` or `PARTICIPANT` via `POST /api/auth/register`.
- **`frontend/organizer.html` (Organizer Dashboard)**:
  - Protected on page load via `requireRole("ORGANIZER")` (redirects unauthenticated users to `index.html` and participants to `participant.html`).
  - Form to schedule a new meeting with optional participant checkboxes.
  - Form to assign additional participants to any existing meeting.
  - Real-time table of all scheduled meetings and assigned participants.
  - Displays backend `409 Conflict` messages in a clear error banner.
- **`frontend/participant.html` (Participant Dashboard)**:
  - Protected on page load via `requireRole("PARTICIPANT")`.
  - Displays all meetings the participant is invited to from `GET /api/meetings/my`.
- **`frontend/js/config.js`**: Uses `/api` automatically when served on port `8080`, or `http://localhost:8080/api` when served separately (and supports `window.APP_API_BASE_URL` for cloud deployment).

---

## 10. Configuration & Running Locally

### Environment Variables
Configured in `src/main/resources/application.properties` (with `.env` auto-imported locally and gitignored):

| Variable | Purpose | Default |
| :--- | :--- | :--- |
| `PORT` | Server port | `8080` |
| `MONGODB_URI` | MongoDB connection string | `mongodb://localhost:27017/meeting_scheduler` |
| `JWT_SECRET` | Secret key for signing JWTs | Local dev fallback (override in prod) |
| `JWT_EXPIRATION_MS` | JWT lifetime in milliseconds | `86400000` (24h) |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend origins | `http://localhost:5500,http://127.0.0.1:5500,http://localhost:3000` |

### Run Command
```powershell
.\mvnw.cmd spring-boot:run
```
Open **`http://localhost:8080`** in your browser. Both the frontend UI and `/api/**` backend endpoints run on port `8080`.

---

## 11. Testing

Run the test suite:
```powershell
.\mvnw.cmd test
```
- **`MeetingSchedulerApplicationTests`**: Boots the full Spring context and verifies connectivity to MongoDB.
- **`MeetingServiceTest`**: Unit tests verifying:
  1. Invalid time range (`endTime <= startTime`) is rejected.
  2. Overlapping meeting assignment throws `SchedulingConflictException` and does not persist.
  3. Non-overlapping / back-to-back meeting assignment succeeds and persists.
  4. Assigning a non-`PARTICIPANT` user is rejected.

---

## 12. Git Workflow & Live Deployment

### Branch Structure
The repository uses 5 modular feature branches merged into `main`:
1. `feature/project-setup` — Maven dependencies, MongoDB & env configuration
2. `feature/database-models` — MongoDB `@Document` entities and repositories
3. `feature/jwt-auth-rbac` — JWT service/filter, Spring Security RBAC, auth APIs, exception handling
4. `feature/meeting-conflict-detection` — Meeting service/controller, conflict detection, unit tests
5. `feature/frontend-and-docs` — Frontend pages, dashboards, and `README.md`

### Deployment Checklist
1. **Backend (Render / Railway)**: Deploy the Spring Boot project and set `MONGODB_URI`, `JWT_SECRET`, and `CORS_ALLOWED_ORIGINS` in the host's environment variables.
2. **Frontend (Netlify / Vercel)**: Set `API_BASE_URL` in `frontend/js/config.js` to your deployed backend `/api` URL and deploy the `frontend/` folder.
3. Update `README.md` with both live links.
