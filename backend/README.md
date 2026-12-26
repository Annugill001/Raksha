# Raksha v2 Backend (Java 21 + Spring Boot 3)

## Quick Start
```bash
cd backend
mvn spring-boot:run
```
Then open:
- **Safety Hub:** `http://localhost:8080/`
- **Login / Signup:** `http://localhost:8080/login.html`
- **Live Safety Map:** `http://localhost:8080/map.html`
- **Safe Walk Timer:** `http://localhost:8080/safewalk.html`
- **Admin Analytics:** `http://localhost:8080/admin.html`
- **H2 Database Console:** `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/raksha_db`, user: `sa`, password: empty)

## Demo Accounts
| Role | Email | Password |
| :--- | :--- | :--- |
| Standard User | `ananya@raksha.app` | `Raksha@123` |
| Standard User | `priya@raksha.app` | `Raksha@123` |
| Administrator | `admin@raksha.app` | `Admin@123` |

## Switching to PostgreSQL or MySQL
- **PostgreSQL:** `mvn spring-boot:run -Dspring-boot.run.profiles=postgres` (set `DB_URL`, `DB_USER`, `DB_PASS`)
- **MySQL:** `mvn spring-boot:run -Dspring-boot.run.profiles=mysql` (set `DB_URL`, `DB_USER`, `DB_PASS`)
- Standalone DDL scripts are located in `src/main/resources/db/schema-postgres.sql` and `schema-mysql.sql`.
