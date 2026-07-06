# Money Manager API

A comprehensive personal finance management REST API built with Spring Boot that enables users to track income, expenses, and manage their financial transactions.

## Live Demo & Repository

- 🌐 **Live Demo**: [https://fza-moneymanager.netlify.app/](https://fza-moneymanager.netlify.app/)
- 💻 **Frontend Repository**: [https://github.com/fikriupm/moneymanager-react](https://github.com/fikriupm/moneymanager-react)

> **Note**: This API is deployed on Render's free tier, which spins down after inactivity. On first use, allow **up to a minute** for it to wake. If it never responds, the service may be suspended — run the stack locally instead (see [Running the Application](#running-the-application) or [deploy/README.md](deploy/README.md)).

### Checking whether the Render deployment is up

1. Open the public health URL: https://money-manager-api-xrpm.onrender.com/api/v1.0/status
2. The first request after idle can take up to a minute (cold start) — wait, then refresh once.
3. Any response means the API is awake; a timeout after ~2 minutes means it's down or suspended (owner: check https://dashboard.render.com for the service state and logs).

## Features

- 🔐 **Authentication & Authorization** - JWT-based secure authentication
- 💰 **Income Management** - Track and manage income sources
- 💸 **Expense Tracking** - Record and categorize expenses
- 📊 **Dashboard Analytics** - View financial summaries and insights
- 🔍 **Advanced Filtering** - Filter transactions by date, amount, and keywords
- 📂 **Category Management** - Organize transactions with custom categories
- 👤 **User Profiles** - Personalized user accounts
- 📧 **Email Notifications** - Stay informed about important events
- 📤 **Excel Export** - Export financial data to Excel format
- 🤖 **AI Category Suggestion** - `POST /ai/categorize` picks the best matching category for a description (Google Gemini via Spring AI)
- 💬 **AI Finance Assistant** - `POST /ai/chat` (full-context "Smart" mode with per-user conversation memory) and `POST /ai/chat-rag` (RAG mode retrieving from a per-user vector store)
- ❤️ **Health Probes** - Spring Boot Actuator liveness/readiness groups for Docker healthchecks and Kubernetes probes

## Technologies

- **Java 21** (records, virtual threads)
- **Spring Boot 3.x** with Spring Security (JWT), Spring Data JPA
- **Spring AI** with the Google Gemini Developer API (`gemini-2.5-flash`)
- **MySQL** (data) and **Redis Stack** (optional RAG vector store; an in-memory store is the default)
- **Maven**, **Lombok**
- **Docker Compose & Kubernetes** deployment — see [deploy/README.md](deploy/README.md)

## Prerequisites

- Java JDK 21 or higher
- Maven 3.6+ (or the included `./mvnw` wrapper)
- MySQL 8+
- A Gemini API key (free from https://aistudio.google.com/apikey) for the AI endpoints
- (Optional) Docker & Docker Compose, Redis Stack for the persistent vector store

## Installation

### 1. Clone the Repository

```bash
git clone <repository-url>
cd moneymanager
```

### 2. Configure Database

Create a MySQL database (default connection settings are in `application.properties`; the schema is created automatically by JPA).

### 3. Configure Secrets

Secrets are **never** committed. Provide them as environment variables, or put them in a git-ignored `application-secret.properties` in the project root (loaded via `spring.config.import`):

```properties
# application-secret.properties (git-ignored)
spring.ai.google.genai.api-key=YOUR_GEMINI_API_KEY
```

| Variable | Purpose |
|----------|---------|
| `GEMINI_API_KEY` | Gemini Developer API key (AI endpoints) |
| `BREVO_USERNAME` / `BREVO_PASSWORD` / `BREVO_FROM_EMAIL` | SMTP for email reports (optional — the app runs without it) |

### 4. Build the Application

```bash
./mvnw clean install
```

## Running the Application

### Using Maven

```bash
./mvnw spring-boot:run
```

### Using Java

```bash
java -jar target/moneymanager-0.0.1-SNAPSHOT.jar
```

### Using Docker (full stack)

The whole stack — MySQL, Redis, this API, and the React frontend — runs with one command:

```bash
cd deploy
cp .env.example .env        # fill in GEMINI_API_KEY, JWT_SECRET, DB password
docker compose up --build
```

Kubernetes manifests (Kustomize) are also included. See [deploy/README.md](deploy/README.md) for both.

The API will be available at `http://localhost:8080/api/v1.0`

## Health Endpoints

Actuator health groups are exposed under the context path (no auth required):

- `GET /api/v1.0/actuator/health` — overall health
- `GET /api/v1.0/actuator/health/liveness` — process is up (Docker healthcheck / K8s liveness)
- `GET /api/v1.0/actuator/health/readiness` — DB + Redis reachable (K8s readiness)

Email (SMTP) health is deliberately excluded so an email-provider outage can never take the API down.


## Security

All endpoints except authentication are secured with JWT tokens. Include the JWT token in the Authorization header:

```
Authorization: Bearer <your-jwt-token>
```

## Configuration Profiles

- **Development**: `application.properties`
- **Production**: `application-prod.properties`

Run with specific profile:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod
```
