#!/usr/bin/env bash
set -e
cd "$(dirname "$0")/backend"
echo "Starting Raksha v2 (Java 21 + Spring Boot 3 + Persistent H2 Database)..."
echo "Web App:    http://localhost:8080"
echo "Login Page: http://localhost:8080/login.html"
echo "H2 Console: http://localhost:8080/h2-console  (JDBC URL: jdbc:h2:file:./data/raksha_db)"
exec mvn spring-boot:run
