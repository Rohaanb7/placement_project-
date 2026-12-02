# Meeting Scheduling Management System (FSD-19)

A full-stack Meeting Scheduling Management System built with **Spring Boot**, **MongoDB**, **JWT authentication**, and a **HTML/CSS/JavaScript** frontend. Organizers can schedule meetings and assign participants while the system automatically prevents overlapping meeting conflicts for any participant.

## Tech Stack

- **Backend**: Java 17, Spring Boot 4.2.0, Spring Security (JWT), Spring Data MongoDB, Bean Validation
- **Database**: MongoDB (MongoDB Atlas / local MongoDB)
- **Frontend**: HTML5, CSS3, Vanilla JavaScript (`fetch` API)
- **Authentication**: Stateless JWT (`jjwt` 0.12.6) + BCrypt password hashing

## User Roles & Permissions

| Role | Permissions |
| :--- | :--- |
| **ORGANIZER** | Register/login, create meetings with date & time range, view all scheduled meetings, view registered participants, assign participants to meetings |
| **PARTICIPANT** | Register/login, view meetings they are invited to |

## Critical Business Rule

- **No Overlapping Meetings for Participants**: Before assigning a participant to a meeting, the backend queries MongoDB (`meeting_participants` collection) for that participant's scheduled meetings on the same `meetingDate` and rejects any assignment where `existing.startTime < newEndTime AND existing.endTime > newStartTime` with HTTP `409 Conflict`.

## API Endpoints

### Authentication (`/api/auth`)
- `POST /api/auth/register` — Register a new user (`name`, `email`, `password`, `role`: `ORGANIZER` | `PARTICIPANT`). Returns JWT + user details.
- `POST /api/auth/login` — Authenticate with `email` and `password`. Returns JWT + user details.

### Users (`/api/users`) — Requires `ORGANIZER` role
- `GET /api/users/participants` — List all registered `PARTICIPANT` users.

### Meetings (`/api/meetings`)
- `POST /api/meetings` (`ORGANIZER`) — Create a meeting (`title`, `description`, `meetingDate`, `startTime`, `endTime`, optional `participantIds`).
- `POST /api/meetings/{id}/participants` (`ORGANIZER`) — Assign participants (`participantIds`) to an existing meeting. Returns `409 Conflict` if any participant has an overlapping meeting.
- `GET /api/meetings` (`ORGANIZER`) — List all scheduled meetings with assigned participants.
- `GET /api/meetings/my` (`PARTICIPANT`) — List meetings assigned to the authenticated participant.

## Database Collections (MongoDB)

- **`users`**: `id` (`_id`), `name`, `email` (unique index), `password` (BCrypt), `role` (`ORGANIZER` | `PARTICIPANT`)
- **`meetings`**: `id` (`_id`), `title`, `description`, `meetingDate`, `startTime`, `endTime`, `organizerId`, `organizerName`, `participantIds`
- **`meeting_participants`**: `id` (`_id`), `meetingId`, `meetingTitle`, `participantId`, `meetingDate`, `startTime`, `endTime`, `assignedAt`, unique compound index on `(meetingId, participantId)`

## Steps to Run Locally

### 1. Configure Environment Variables
Copy `.env.example` to `.env` (already gitignored) and set:
- `MONGODB_URI` (your MongoDB Atlas URI or `mongodb://localhost:27017/meeting_scheduler`)
- `JWT_SECRET` (a strong 32+ character secret)
- `CORS_ALLOWED_ORIGINS` (default: `http://localhost:5500,http://127.0.0.1:5500,http://localhost:3000`)

### 2. Run the Application (Backend + Frontend on Port 8080)
```powershell
.\mvnw.cmd spring-boot:run
```
Both the backend API and the frontend UI are available at **`http://localhost:8080`**.

*(Optional)* You can also serve the `frontend/` folder separately (e.g. `python -m http.server 5500`).

## Live Deployment Links

- **Live Frontend**: _Add your deployed frontend URL here (e.g., Vercel / Netlify)_
- **Live Backend**: _Add your deployed backend URL here (e.g., Render / Railway)_
