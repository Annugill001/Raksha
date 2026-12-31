# Raksha Backend (Spring Boot)

Java 21 + Spring Boot 3 backend with JPA/Hibernate, JWT auth, and H2 (file-based) by default.

## Run
```bash
mvn spring-boot:run
```

- App: `http://localhost:8080`
- Login: `http://localhost:8080/login.html`
- H2 Console: `http://localhost:8080/h2-console`
  - JDBC URL: `jdbc:h2:file:./data/raksha_db`
  - User: `sa`
  - Password: *(empty)*

## Switch Database

- **PostgreSQL:** `mvn spring-boot:run -Dspring-boot.run.profiles=postgres`
- **MySQL:** `mvn spring-boot:run -Dspring-boot.run.profiles=mysql`

Set `DB_URL`, `DB_USER`, and `DB_PASS` as environment variables. Schema scripts are in `src/main/resources/db/`.

## Admin Account

Set `ADMIN_EMAIL` and `ADMIN_PASSWORD` in your environment before the first run to override the default admin account.
