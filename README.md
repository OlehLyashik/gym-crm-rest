# Gym CRM — RESTful API (Submodule 03.03)

Spring MVC + Hibernate/MySQL REST API implementation for Gym CRM.

## Key Additions Over `gym-crm-hibernate`
- **Spring Web MVC (`WebAppInitializer`, `WebMvcConfig`)**: WAR deployment configuration without Spring Boot, Jackson `JavaTimeModule` support, and Jakarta Bean Validation (`@Valid`).
- **17 REST Endpoints** across `AuthController`, `TraineeController`, `TrainerController`, and `TrainingController` under `/api/v1` with Swagger/OpenAPI annotations (`@Operation`, `@ApiResponses`).
- **Strict Request/Response DTOs (`dto/request`, `dto/response`)** and `DtoMapper`: entities are never exposed directly over HTTP and passwords are never returned in profile responses.
- **Centralized Error Handling (`GlobalExceptionHandler`)**: maps authentication (`401`), not-found (`404`), validation/bad-request (`400`), and unexpected errors (`500`) to structured JSON responses including `transactionId`.
- **Two-Level Logging (`TransactionLoggingFilter` + Logback MDC)**: generates/propagates `X-Transaction-Id` per request and logs endpoint call details while masking password fields.

## Running Tests & Coverage
```bash
mvn test
mvn verify
```
