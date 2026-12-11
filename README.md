# Placement Prep Test Platform

A full-stack timed MCQ test platform where students practice aptitude, reasoning, verbal, and technical tests with server-side timing, instant auto-grading, topic-level weakness analytics, and leaderboards.

## Tech Stack

- **Frontend:** HTML5, CSS3 (Grid & Flexbox), JavaScript (ES6 Fetch API), Chart.js (CDN)
- **Backend:** Java 17+, Spring Boot 3.4, Spring Web, Spring Data JPA (Hibernate), Spring Security + JWT (`jjwt`), BCrypt, Jakarta Bean Validation, OpenCSV, Springdoc OpenAPI (Swagger UI)
- **Database:** MySQL 8 (`schema.sql` + `data.sql` with `ddl-auto=validate`)
- **Testing:** JUnit 5, Mockito, Spring Boot Test (`MockMvc`), H2 (MySQL mode for test suite)

## ER Summary (8 Tables)

- `users` (1 — N `attempts`)
- `topics` (1 — N `questions`)
- `questions` (1 — N `options`, strictly 4 options with 1 correct)
- `tests` (N — N `questions` via `test_questions`)
- `attempts` (1 — N `attempt_answers`, indexed on `(test_id, score)`)
- `attempt_answers` (`UNIQUE (attempt_id, question_id)` for idempotent answer upserts)

## Local Setup

1. Ensure **JDK 17+** and **MySQL 8** are running locally.
2. Create the database (or let JDBC auto-create it via `createDatabaseIfNotExist=true`):
   ```sql
   CREATE DATABASE IF NOT EXISTS prep_platform;
   ```
3. Set environment variables (see `.env.example`):
   - `DB_USERNAME` (default `root`)
   - `DB_PASSWORD` (default `root`)
   - `JWT_SECRET` (at least 32 characters)
4. Run the application using the included Maven Wrapper:
   - Windows: `.\mvnw.cmd spring-boot:run`
   - Linux/macOS: `./mvnw spring-boot:run`
5. Open:
   - App: `http://localhost:8080`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`

## Demo Logins & Starter Flow

- **Admin (seeded by `data.sql`):** `admin@prep.com` / `admin123`
- Log in as Admin → open **Question Bank** → click **Import CSV** and upload `sample_questions.csv` (16 questions across all 4 categories).
- Open **Test Builder** → create a test, add questions manually or randomly, and click **Publish**.
- Register a Student account at `http://localhost:8080` to take the test, review answers, inspect weak topics, and view the leaderboard.

## Running Tests

```bash
./mvnw test
```
(Windows: `.\mvnw.cmd test`)

## Docker Deployment

```bash
docker build -t prep-platform .
docker run -p 8080:8080 -e DB_URL=... -e DB_USERNAME=... -e DB_PASSWORD=... -e JWT_SECRET=... prep-platform
```
