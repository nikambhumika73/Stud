# StudentHelp Backend

Java 21 + Spring Boot 4.2.0 Modular Monolith backend for the StudentHelp Campus Placement Management Portal.

## Tech Stack
- Java 21, Spring Boot 4.2.0 (WebMVC, Data JPA, Validation, Security)
- MySQL 8.0 target dialect (embedded H2 in `MYSQL` mode for local `dev` and `test` profiles)
- Maven Wrapper (`./mvnw.cmd`)

## Running Locally (`dev` profile)
```powershell
cd d:\workshop\backend
.\mvnw.cmd spring-boot:run
```
- Base URL: `http://localhost:8080/api/v1`
- Health Check: `GET http://localhost:8080/api/v1/health`
- Demo Seed Users (`dev` profile, password `DemoPass@2026`):
  - Student: `ananya.nair@college.edu`
  - Placement Officer: `r.mehta@placement.college.edu`
  - Approved Recruiter (Kinetix): `talent@kinetixsystems.com`
  - Pending Recruiter (Helios): `hr@heliosrobotics.in`
  - Admin: `sysadmin@college.edu`

## Running Tests
```powershell
cd d:\workshop\backend
.\mvnw.cmd test
```

## Documentation
See `/docs` (`CONTEXT.md`, `ARCHITECTURE.md`, `API_CONTRACT.md`, `DATABASE.md`, `SECURITY.md`, `DECISIONS.md`, `DEPLOYMENT.md`).
