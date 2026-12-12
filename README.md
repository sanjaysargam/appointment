# Appointment Booking System

Java Full Stack Bootcamp – Topic 06. Providers publish time slots; customers book them clash-free, cancel, and join a **waiting list** (surprise feature) that auto-assigns a freed slot. A **reminder** banner shows appointments in the next 24h.

**Stack:** React (Vite) · Java 17 · Spring Boot 3 · Spring Security + JWT · Spring Data JPA · PostgreSQL/MySQL (H2 for local dev)

## Features
- Register / login as **Provider** or **Customer** (JWT, BCrypt passwords, role-based access)
- Provider: add time slots (overlapping slots rejected), delete free slots, see bookings + waitlist size, cancel bookings
- Customer: browse upcoming slots, book, cancel, join/leave waiting list
- Clash-free booking:
  - a slot can be booked once (`@Version` optimistic locking blocks concurrent double booking)
  - a customer cannot hold two overlapping bookings
- Cancellation frees the slot and gives it to the first eligible customer on its waiting list

## Run locally
```bash
cd backend && mvn spring-boot:run        # http://localhost:8080 (in-memory H2)
cd frontend && npm install && npm run dev # http://localhost:5173
```
Use PostgreSQL by setting env vars before starting the backend:
```
DB_URL=jdbc:postgresql://localhost:5432/appointments DB_USER=postgres DB_PASSWORD=postgres
```
(MySQL: `DB_URL=jdbc:mysql://localhost:3306/appointments`)

## API
| Method | Path | Role |
|---|---|---|
| POST | `/api/auth/register` `{name,email,password,role}` | public |
| POST | `/api/auth/login` `{email,password}` | public |
| GET | `/api/slots` (upcoming) | any |
| GET | `/api/slots/mine` | provider |
| POST | `/api/slots` `{startTime,endTime}` | provider |
| DELETE | `/api/slots/{id}` | provider |
| POST | `/api/slots/{id}/book` | customer |
| POST | `/api/slots/{id}/waitlist` | customer |
| GET/DELETE | `/api/waitlist`, `/api/waitlist/{id}` | customer |
| GET | `/api/bookings` | any |
| POST | `/api/bookings/{id}/cancel` | owner / provider |

## Deploy
1. **Database:** create a free PostgreSQL (Render, Neon, Supabase…).
2. **Backend → Render:** New → Blueprint → pick this repo (uses `render.yaml` + `backend/Dockerfile`). Set `DB_URL`, `DB_USER`, `DB_PASSWORD`, `CORS_ORIGINS` (your Vercel URL).
3. **Frontend → Vercel:** import repo, Root Directory = `frontend`, framework = Vite, env `VITE_API_URL=https://<your-backend>.onrender.com`.
