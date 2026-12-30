# CampusConnect — REST API Documentation

Base URL: `/api/v1`  
Interactive Swagger UI: `/swagger-ui.html`  
OpenAPI JSON: `/v3/api-docs`

All endpoints return a standard JSON envelope:
```json
{
  "success": true,
  "message": "Success",
  "data": { },
  "timestamp": "2026-12-30T12:00:00Z"
}
```

Authentication: Pass `Authorization: Bearer <accessToken>` header (also mirrored via HttpOnly cookie `cc_token`).

## 1. Authentication (`/api/v1/auth`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/register` | Public | Student self-registration |
| POST | `/login` | Public | Unified Student / Faculty / Admin login |
| POST | `/faculty-login` | Public | Faculty-only portal login |
| POST | `/logout` | Public | Clear session cookie |
| POST | `/forgot-password` | Public | Generate password reset token |
| POST | `/reset-password` | Public | Reset password with token |
| GET | `/me` | Auth | Current user profile |
| POST | `/change-password` | Auth | Change current password |

## 2. Public (`/api/v1/public` & reference)
| Method | Endpoint | Description |
|---|---|---|
| GET | `/public/stats` | Live counts (flagged `demoData: true` in demo profile) |
| POST | `/public/contact` | Submit Contact Us message |
| GET | `/departments`, `/courses`, `/classes` | Reference academic dropdowns |

## 3. Dashboards (`/api/v1/dashboard`)
- `GET /student` (`STUDENT`)
- `GET /faculty` (`FACULTY`)
- `GET /admin` (`ADMIN`)

## 4. Academic (`/api/v1/academic`)
- `GET /subjects`, `GET /subjects/{subjectId}/students`
- `GET /attendance/me` (`STUDENT`)
- `GET /attendance/calculator?attended=11&total=16&target=75`
- `GET /attendance/subject/{id}/report`, `GET /attendance/subject/{id}/date/{date}`, `POST /attendance/mark` (`FACULTY`/`ADMIN`)
- `GET/POST/DELETE /timetable`
- `GET/POST/DELETE /materials`, `GET /materials/{id}/download`
- `GET/POST /assignments`, `POST /assignments/{id}/submit`, `GET /assignments/{id}/submissions`, `PATCH /submissions/{subId}/grade`
- `GET/POST /exams`, `POST /exams/{examId}/results`

## 5. Campus (`/api/v1/campus`)
- `GET/POST/DELETE /announcements`, `POST /announcements/{id}/read`, `GET /announcements/{id}/attachment`
- `GET/POST /events`, `POST /events/{id}/register`, `GET /events/registrations/{regId}/qr` (PNG), `POST /events/check-in`, `GET /events/{id}/participants`
- `GET/POST/DELETE /locations` (Leaflet campus map pins)
- `GET/POST /clubs`, `POST /clubs/{id}/join`, `GET/POST /sports`
- `GET/POST /books`, `POST /books/{id}/reserve`, `GET /books/issues`, `PATCH /books/issues/{id}`
- `GET/POST /placements`, `POST /placements/{id}/apply` (multipart resume), `GET /placements/my-applications`, `PATCH /placements/applications/{appId}/status`

## 6. Community (`/api/v1/community`)
- `GET/POST/DELETE /posts`, `POST /posts/{id}/like`, `POST /posts/{id}/share`, `GET/POST /posts/{id}/comments`, `POST /posts/{postId}/vote/{optionId}`
- `POST /report`
- `GET/POST /marketplace`, `PATCH /marketplace/{id}/status`
- `GET/POST /lost-found`, `POST /lost-found/{itemId}/claim`, `GET /lost-found/claims`, `PATCH /lost-found/claims/{id}`

## 7. Tools (`/api/v1/tools`)
- `GET /ai/status`, `POST /ai/chat`
- `GET/POST /conversations`, `GET/POST /conversations/{id}/messages`, `GET /messages/{msgId}/attachment`
- `GET /notifications`, `PATCH /notifications/{id}/read`, `POST /notifications/read-all`
- `GET/POST /complaints`, `PATCH /complaints/{id}`

## 8. Admin (`/api/v1/admin` — `ADMIN` only)
- `GET/POST/PUT /students`, `GET/POST/PUT /faculty`, `PATCH /users/{userId}/status`
- `POST/DELETE /departments`, `POST /courses`, `POST /classes`, `GET/POST /subjects`, `PUT /subjects/{id}/assign-faculty`, `POST /enrollments`
- `GET/PATCH /reports`, `GET/PUT /settings`, `GET /audit-logs`, `GET /contact-messages`, `PATCH /contact-messages/{id}/resolve`
