# Gym CRM REST API

RESTful backend service for managing Gym CRM trainees, trainers, authentication, and training sessions built with Spring MVC 6, Hibernate 6, and Jakarta EE.

## Tech Stack
- **Java:** 21
- **Framework:** Spring Framework 6.1.14 (Spring MVC, Spring ORM, Spring Context, Spring Security Crypto)
- **Persistence:** Hibernate 6.6.1, MySQL 8 (HikariCP), H2 (for DAO tests)
- **Validation & JSON:** Jakarta Bean Validation (Hibernate Validator 8), Jackson 2.18.1
- **API Documentation:** Springdoc OpenAPI 2.6.0 (/v3/api-docs)
- **Build & Testing:** Maven (WAR packaging), JUnit 5, Mockito, Hamcrest, JaCoCo (>= 80% instruction coverage)
- **Runtime Server:** Apache Tomcat 10.1

## Prerequisites & Database Setup
1. Install JDK 21, Maven 3.9+, MySQL 8, and Apache Tomcat 10.1.
2. Create a MySQL database (e.g., gym_crm) and configure connection properties in src/main/resources/application.properties (or via env vars: DB_URL, DB_USERNAME, DB_PASSWORD).
3. On application startup, TrainingTypeDataInitializer automatically seeds the default training types (Cardio, Strength, Yoga, CrossFit, Pilates) if they do not exist.

## Build & Run
- Run unit/integration tests and verify JaCoCo coverage: mvn clean verify
- Deploy target/gym-crm-rest-1.0-SNAPSHOT.war to Tomcat 10.1 with context /gym-crm-rest (or run via IntelliJ IDEA SmartTomcat).
- Base URL: http://localhost:8080/gym-crm-rest
- OpenAPI Spec (JSON): http://localhost:8080/gym-crm-rest/v3/api-docs

## API Endpoints Overview
All protected endpoints require HTTP Basic authentication (Authorization: Basic <base64(username:password)>).

### Authentication (/api/v1/auth)
- GET /api/v1/auth/login - Authenticate user credentials
- PUT /api/v1/auth/login - Change user password

### Trainees (/api/v1/trainees)
- POST /api/v1/trainees - Register a new trainee (public)
- GET /api/v1/trainees/{username} - Get trainee profile
- PUT /api/v1/trainees/{username} - Update trainee profile
- DELETE /api/v1/trainees/{username} - Delete trainee profile and cascade trainings
- GET /api/v1/trainees/{username}/unassigned-trainers - List active trainers not assigned to the trainee
- PUT /api/v1/trainees/{username}/trainers - Replace trainee's assigned trainers list
- GET /api/v1/trainees/{username}/trainings - Filter trainee trainings (periodFrom, periodTo, trainerName, trainingType)
- PATCH /api/v1/trainees/{username}/status - Activate/deactivate trainee profile

### Trainers (/api/v1/trainers)
- POST /api/v1/trainers - Register a new trainer (public)
- GET /api/v1/trainers/{username} - Get trainer profile
- PUT /api/v1/trainers/{username} - Update trainer profile
- GET /api/v1/trainers/{username}/trainings - Filter trainer trainings (periodFrom, periodTo, traineeName)
- PATCH /api/v1/trainers/{username}/status - Activate/deactivate trainer profile

### Trainings (/api/v1)
- POST /api/v1/trainings - Add a new training session
- GET /api/v1/training-types - Retrieve available training types
