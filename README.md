<p align="center">
  <img src="https://img.icons8.com/emoji/96/hot-beverage.png" alt="BeanLine" width="80"/>
</p>

<h1 align="center">BeanLine — Backend</h1>

<p align="center">
  <strong>Smart Priority Queue Engine for a Coffee Shop</strong><br/>
  Built with Spring Boot 3 &bull; Java 17 &bull; In-Memory Store
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white" alt="Java 17"/>
  <img src="https://img.shields.io/badge/Spring%20Boot-3.2.2-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot"/>
  <img src="https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven&logoColor=white" alt="Maven"/>
  <img src="https://img.shields.io/badge/API%20Docs-Swagger%20UI-85EA2D?logo=swagger&logoColor=black" alt="Swagger"/>
  <img src="https://img.shields.io/badge/Docker-Ready-2496ED?logo=docker&logoColor=white" alt="Docker"/>
</p>

---

## 📋 Overview

BeanLine Backend is the core engine behind a **smart coffee shop queue management system**. Instead of a simple FIFO queue, it uses a **dynamic priority scoring algorithm** that balances speed, fairness, and customer loyalty to decide which order gets prepared next.

### Key Highlights

| Feature | Description |
|---|---|
| **Priority Scoring Engine** | Multi-factor scoring (wait time 40%, complexity 25%, urgency 25%, loyalty 10%) |
| **Fairness Protection** | Orders skipped 3+ times get a +20pt penalty boost per extra skip |
| **Emergency Escalation** | Orders waiting >8 minutes receive an automatic +50pt emergency boost |
| **Multi-Barista Support** | 3 concurrent baristas with independent order assignment |
| **Real-Time Metrics** | Average wait time, max wait time, timeout rate tracking |
| **Manager Alerts** | Automatic alerts when orders exceed wait thresholds |
| **Simulation Engine** | Run load-test scenarios to validate queue behavior |

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────┐
│                   REST Controllers                   │
│  Order · Barista · Manager · Metrics · Simulation    │
├─────────────────────────────────────────────────────┤
│                   Service Layer                      │
│  OrderService · BaristaService · AlertService        │
│  MetricsService · SchedulerService · SimulationSvc   │
├─────────────────────────────────────────────────────┤
│              Priority Scoring Engine                 │
│  Wait Time · Complexity · Urgency · Loyalty · Skip   │
├─────────────────────────────────────────────────────┤
│             In-Memory Repositories                   │
│         (No external database required)              │
└─────────────────────────────────────────────────────┘
```

---

## 🧮 Priority Scoring Algorithm

Each waiting order is scored on a **0–100 scale**:

| Factor | Weight | Logic |
|---|---|---|
| **Wait Time** | 40% | Linearly increases as wait approaches the max threshold |
| **Complexity** | 25% | Simpler drinks (Cold Brew = 1 min) score higher to clear the queue faster |
| **Urgency** | 25% | Exponential boost as wait time nears 10 minutes |
| **Loyalty** | 10% | GOLD members receive the full 10-point bonus |

**Fairness rules** prevent starvation:
- Orders skipped **1–2 times** → tolerated (quick drinks may jump ahead)
- Orders skipped **3+ times** → `+20` penalty boost per additional skip
- Orders waiting **>8 minutes** → `+50` emergency boost

---

## 🍵 Supported Drinks

| Drink | Prep Time |
|---|---|
| Cold Brew | 1 min |
| Espresso | 2 min |
| Americano | 2 min |
| Latte | 4 min |
| Cappuccino | 4 min |
| Mocha | 6 min |

---

## 🚀 Getting Started

### Prerequisites

- **Java 17+**
- **Maven 3.8+**

### Run Locally

```bash
# Clone the repository
git clone https://github.com/kundan1729/Coffee-Queue-backend.git
cd Coffee-Queue-backend

# Build
mvn clean compile

# Run
mvn spring-boot:run
```

The server starts on **http://localhost:8080**.

### Run with Docker

```bash
# Build the image
docker build -t beanline-backend .

# Run the container
docker run -p 8080:8080 beanline-backend

# (Optional) Override the port
docker run -p 9090:9090 -e SERVER_PORT=9090 beanline-backend
```

Or pull directly from Docker Hub:

```bash
docker pull kd23/beanline-backend
docker run -p 8080:8080 kd23/beanline-backend
```

---

## 📡 API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/orders` | Create a new order |
| `GET` | `/api/orders/queue` | Get the current priority queue |
| `GET` | `/api/barista/status` | Get current barista status |
| `GET` | `/api/barista/all` | Get all baristas and their assignments |
| `POST` | `/api/baristas/{id}/complete` | Complete a specific barista's order |
| `GET` | `/api/manager/metrics` | Get real-time queue metrics |
| `GET` | `/api/manager/alerts` | Get active manager alerts |
| `POST` | `/api/manager/simulation` | Run a simulation scenario |

### Swagger UI

Once the app is running, visit:

```
http://localhost:8080/swagger-ui.html
```

---

## 📁 Project Structure

```
src/main/java/com/coffeeshop/
├── SmartQueueApplication.java      # Entry point
├── config/                         # CORS, Swagger, Data initializer
├── controller/                     # REST API endpoints
├── dto/                            # Request/Response objects
├── engine/
│   └── PriorityScoringEngine.java  # Core priority algorithm
├── enums/                          # DrinkType, CustomerType, LoyaltyType, etc.
├── exception/                      # Custom exceptions & handlers
├── model/                          # Order, Barista, Alert, Metrics
├── repository/                     # In-memory data stores
└── service/                        # Business logic layer
```

---

## ⚙️ Configuration

| Property | Default | Description |
|---|---|---|
| `server.port` | `8080` | Server port (override with `SERVER_PORT` env var) |
| `springdoc.swagger-ui.enabled` | `true` | Enable/disable Swagger UI |
| `logging.level.com.coffeeshop.engine` | `DEBUG` | Priority engine log level |

---

## 🐳 Docker

The Dockerfile uses a **multi-stage build**:

1. **Build stage** — `maven:3.9-eclipse-temurin-17-alpine` compiles the JAR
2. **Runtime stage** — `eclipse-temurin:17-jre-alpine` runs it with a non-root user

Final image size: **~200 MB**

---

## 🔗 Related

- **Frontend**: [Coffee-Queue-frontend](https://github.com/kundan1729/Coffee-Queue-frontend) — React + Vite UI
- **Docker Hub**: [`kd23/beanline-backend`](https://hub.docker.com/r/kd23/beanline-backend)

---

## 📄 License

This project is for educational and demonstration purposes.
