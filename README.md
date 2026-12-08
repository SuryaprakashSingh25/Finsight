# FinSight — Institutional AI Financial Research Engine

[![Java](https://img.shields.io/badge/Java-21-orange.svg?style=flat-square&logo=openjdk)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5-brightgreen.svg?style=flat-square&logo=springboot)](https://spring.io/projects/spring-boot)
[![Spring AI](https://img.shields.io/badge/Spring_AI-1.1.8-blue.svg?style=flat-square)](https://spring.io/projects/spring-ai)
[![Angular](https://img.shields.io/badge/Angular-18-red.svg?style=flat-square&logo=angular)](https://angular.dev/)
[![pgvector](https://img.shields.io/badge/PostgreSQL-17_w%2F_pgvector-blue.svg?style=flat-square&logo=postgresql)](https://github.com/pgvector/pgvector)
[![Redis](https://img.shields.io/badge/Redis-7_Alpine-crimson.svg?style=flat-square&logo=redis)](https://redis.io/)
[![Build & Deploy](https://github.com/SuryaprakashSingh25/finsight/actions/workflows/deploy.yml/badge.svg)](https://github.com/SuryaprakashSingh25/finsight/actions)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=SuryaprakashSingh25_finsight&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=SuryaprakashSingh25_finsight)

**FinSight** is a multi-tenant AI financial intelligence platform that generates quantitative, grounded executive tear sheets, financial ratios, and comparative research reports from multi-page SEC 10-K disclosures, earnings filings, and live market feeds.

By pairing hybrid document vector retrieval (**RAG**) with the **Model Context Protocol (MCP)**, deterministic financial mathematics, and real-time market data, FinSight minimizes LLM numerical hallucination while delivering sub-20ms cached tear-sheet retrieval in production.

**Live Production App:** [https://finsight-jet-chi.vercel.app](https://finsight-jet-chi.vercel.app)

---

## Key Highlights & Architectural Pillars

- **Deterministic Financial Intelligence:** LLMs synthesize narrative insights, while all quantitative formulas (Altman Z-Score, DuPont 3-way ROE decomposition, CAGR, Free Cash Flow, Debt-to-Equity, and Margins) are executed by deterministic MCP tools on port `8081`.
- **Model Context Protocol (MCP) Server:** A dedicated microservice exposing live market quotes (`getLiveMarketQuote`), financial news RSS feeds (`getRecentCompanyNews`), and financial calculators via Spring AI MCP Streamable HTTP.
- **Dual-Mode Vector Embeddings:** Uses **Cloudflare Workers AI** (`@cf/baai/bge-base-en-v1.5`, 768 dimensions) in production (`prod` profile) and local **Ollama** (`nomic-embed-text`, 768 dimensions) in development (`default` profile), backed by a 768-dimension HNSW index in PostgreSQL `pgvector`.
- **Resilient Multi-Provider LLM Routing:** Automatic failover across OpenRouter (`openrouter/free`), Google Gemini, and Groq to handle rate limits and provider throttling transparently.
- **Strict Multi-Tenant Isolation:** Per-user document isolation enforced at the ingestion, embedding, and vector-search layers via PostgreSQL JSONB metadata scoping (`uploaded_by`).
- **Sub-20ms Redis Caching:** Cache-aside tear sheet storage keyed by tenant, company, and fiscal period (`finsight:tearsheet:{userId}:{company}:{period}`), automatically evicted upon catalog modification.
- **Real-Time SSE Streaming UX:** End-to-end token and status streaming over Server-Sent Events (SSE) with native `ReadableStream` consumption in Angular and async Spring Security dispatcher support.
- **Automated CI/CD & Observability:** GitHub Actions quality gate (JUnit 5 + SonarQube Cloud) gating Docker builds to GHCR and SSH deployment to AWS EC2, monitored via Grafana Cloud (OpenTelemetry metrics + Loki logs).

---

## Production Cloud Architecture

```mermaid
flowchart TB
    Vercel["Vercel<br/>Hosts Angular Static Bundle"] -.->|"1. Serves JS/CSS Bundle"| Browser

    subgraph Browser["Analyst Browser (Client Runtime)"]
        SPA["Angular 18 SPA<br/>(Signals • HttpClient • SSE ReadableStream)"]
    end

    SPA -->|"2. HTTPS REST / JWT / SSE Stream<br/>(https://16.178.129.195.nip.io/api/*)"| Caddy

    subgraph EC2["AWS EC2 Production Host (Docker Compose)"]
        Caddy["Caddy Reverse Proxy<br/>Automatic TLS via nip.io"] -->|"Reverse Proxy :8080"| Backend["Spring Boot 3.5 Backend<br/>Java 21 • JWT Security • SSE"]
        Backend -->|"Streamable HTTP :8081"| MCP["Standalone MCP Server<br/>9 Financial & Market Tools"]
        Backend <-->|"Cache-Aside TTL 6h"| Redis[("Redis 7 Alpine<br/>TearSheet Cache")]
        Backend <-->|"JDBC / HNSW 768-dim"| Postgres[("PostgreSQL 17 + pgvector<br/>Users & Tenant Vectors")]
        Alloy["Grafana Alloy Agent<br/>OTel Metrics + Container Logs"] -.->|"Telemetry"| Grafana["Grafana Cloud<br/>Loki & Prometheus"]
    end

    Backend -->|"REST Embeddings 768-d"| CF["Cloudflare Workers AI<br/>@cf/baai/bge-base-en-v1.5"]
    Backend -->|"Failover Inference"| LLM["OpenRouter / Gemini / Groq"]
    MCP -->|"Market Quotes & RSS"| Market["Yahoo Finance & Google News"]
```

---

## Technology Stack

### Backend & AI
- **Core Runtime:** Java 21 (LTS), Spring Boot 3.5, Spring Security 6 (Stateless JWT + Async SSE Dispatch)
- **AI & Protocol Integration:** Spring AI 1.1.8, Spring AI MCP Client/Server (`@McpTool`), Custom `CloudflareEmbeddingModel`
- **Data & Vector Store:** PostgreSQL 17 with `pgvector` (768-dim HNSW index), Spring Data JPA & `JdbcClient`
- **Caching:** Spring Data Redis, Redis 7 Alpine
- **Document & Feed Processing:** Apache PDFBox, TokenTextSplitter, Rome Tools (RSS), Jackson JSR310

### Frontend
- **Framework:** Angular 18 (Standalone Components, Signals, RxJS)
- **Networking & Streaming:** Native `fetch` + `ReadableStream` for SSE, Functional `HttpInterceptorFn` for JWT injection
- **Hosting:** Vercel Edge Network with SPA rewrite rules (`vercel.json`)

### Cloud Infrastructure, CI/CD & Observability
- **Compute & Networking:** AWS EC2 (Ubuntu + 2 GB Swap), Docker Compose (`docker-compose.prod.yml`), Caddy v2 reverse proxy with automatic HTTPS (`nip.io`)
- **CI/CD & Code Quality:** GitHub Actions, JUnit 5 + Mockito, SonarQube Cloud Quality Gate, GitHub Container Registry (`ghcr.io`)
- **Observability:** Grafana Cloud (Loki log aggregation & OpenTelemetry metrics) via Grafana Alloy

---

## Directory Structure

```text
finsight/
├── .github/workflows/
│   └── deploy.yml             # CI/CD: JUnit + SonarCloud gate -> GHCR build -> EC2 SSH deploy
├── backend/
│   ├── src/main/java/com/finsight/backend/
│   │   ├── agent/             # MCP ChatClient and Agent Configurations
│   │   ├── ai/                # Multi-Provider Model Router & Fallback
│   │   ├── auth/              # JWT Service, User Entity, SecurityConfig (Async SSE)
│   │   ├── catalog/           # Company Catalog & Tenant Aggregations
│   │   ├── config/            # CloudflareEmbeddingModel, Redis & Jackson Setup
│   │   ├── mcp/               # McpAgentService & Tool Callback Bindings
│   │   ├── overview/          # Dashboard Stats & Real-Time Query Projections
│   │   ├── rag/               # Chunking, Ingestion, & User-Scoped Vector Search
│   │   └── tearsheet/         # TearSheet Orchestrator & Cache-Aside Layer
│   ├── src/main/resources/
│   │   ├── application.yml         # Local dev profile (Ollama embeddings)
│   │   └── application-prod.yml    # Production profile (Cloudflare AI, SSL, OTel)
│   └── Dockerfile             # Multi-stage Maven + Eclipse Temurin 21 Alpine build
├── mcp-server/
│   ├── src/main/java/com/finsight/mcp/
│   │   └── tools/             # CalculatorTool, MarketDataTool, FinancialNewsTool
│   └── Dockerfile             # Multi-stage build for standalone MCP microservice
├── frontend/
│   ├── src/app/
│   │   ├── core/              # AuthService, Functional Interceptors, SSE Stream Clients
│   │   ├── features/          # Overview, Companies, Documents, Research, Compare
│   │   └── layout/            # Sidebar, Topbar, Modals, Workspace Shell
│   └── vercel.json            # SPA fallback routing for Vercel deployment
├── docker-compose.yml         # Local development infrastructure (Postgres, Redis, Ollama)
└── docker-compose.prod.yml    # Production stack (Caddy, Backend, MCP, Postgres, Redis, Alloy)
```

---

## Local Development Setup

### Prerequisites
- **Java Development Kit (JDK):** Version 21+
- **Node.js & npm:** Node v20+ / npm v10+
- **Docker & Docker Compose:** Running daemon
- **API Keys:** [OpenRouter](https://openrouter.ai/) (plus optional [Groq](https://console.groq.com/) / [Google AI Studio](https://aistudio.google.com/) keys)

### 1. Clone & Start Local Infrastructure
```bash
git clone https://github.com/SuryaprakashSingh25/finsight.git
cd finsight
docker compose up -d
```

### 2. Configure Environment Variables
```bash
export OPENROUTER_API_KEY="your-openrouter-key"
export GROQ_API_KEY="your-groq-key"
export GEMINI_API_KEY="your-gemini-key"
export JWT_SECRET="your-256-bit-base64-secret"

export SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/finsight"
export SPRING_DATASOURCE_USERNAME="finsight"
export SPRING_DATASOURCE_PASSWORD="finsight"
export REDIS_HOST="localhost"
export REDIS_PORT="6379"
```

### 3. Start MCP Server, Backend & Frontend
```bash
# Terminal 1: Standalone MCP Server (Port 8081)
cd mcp-server && mvn spring-boot:run

# Terminal 2: Spring Boot Backend (Port 8080)
cd backend && mvn spring-boot:run

# Terminal 3: Angular Frontend (Port 4200)
cd frontend && npm install && npm start
```

---

## Production Deployment & CI/CD

### Cloud Topology
- **Frontend (Vercel):** Deployed from `frontend/` with production environment API URL targeting `https://16.178.129.195.nip.io` and `vercel.json` rewrites for client-side routing.
- **Backend & Data Tier (AWS EC2):** Orchestrated via `docker-compose.prod.yml` with `.env.prod` secrets injection:
    - `finsight-caddy`: Terminates TLS automatically via Let's Encrypt (`16.178.129.195.nip.io`) and proxies REST/SSE traffic to `finsight-backend:8080`.
    - `finsight-backend`: Runs with `SPRING_PROFILES_ACTIVE=prod` and `CloudflareEmbeddingModel` (`768` dimensions).
    - `finsight-mcp`: Internal Streamable HTTP microservice reachable on the private Docker network at `http://finsight-mcp:8081`.
    - `finsight-postgres` & `finsight-redis`: Persistent Docker volumes for `pgvector` HNSW indexes and tear-sheet cache.
    - `grafana-alloy`: Ships container logs and OpenTelemetry metrics to Grafana Cloud.

### Automated CI/CD Pipeline
Every push to `main` triggers `.github/workflows/deploy.yml`:
1. **`quality` Gate:** Runs Maven unit tests (`backend` & `mcp-server`) and executes a **SonarQube Cloud** static analysis scan.
2. **`build-and-push`:** Builds multi-stage Alpine Docker images for `finsight-backend` and `finsight-mcp` and pushes them to `ghcr.io`.
3. **`deploy`:** Connects to AWS EC2 over SSH, pulls the newly verified images, recreates updated containers with zero-orphan cleanup, and prunes dangling images.

---

## Model Context Protocol (MCP) Server Specification

FinSight delegates real-time market data retrieval and quantitative math to a standalone MCP microservice running on port `8081` via Spring AI MCP annotations (`@McpTool`).

| Tool Name | Parameters | Return Type | Mathematical Formula / Implementation | Purpose & Valuation Context |
| :--- | :--- | :--- | :--- | :--- |
| `getLiveMarketQuote` | `symbol: String` | `String` | Yahoo Finance Chart API (`/v8/finance/chart/{symbol}`) | Fetches real-time price, 52-week range, currency, trading exchange, and day volume. |
| `getRecentCompanyNews` | `companyOrTicker: String` | `String` | Google News Financial RSS Feed (`news.google.com/rss`) | Aggregates top 5 recent earnings and market headlines with timestamped source links. |
| `altmanZScore` | `workingCapital`, `retainedEarnings`, `ebit`, `marketValueOfEquity`, `sales`, `totalAssets`, `totalLiabilities` | `double` | $1.2X_1 + 1.4X_2 + 3.3X_3 + 0.6X_4 + 0.999X_5$ | Assesses credit risk and bankruptcy likelihood (Safe $> 2.99$, Grey $1.81\text{–}2.99$, Distress $< 1.81$). |
| `dupontAnalysis` | `netIncome`, `revenue`, `totalAssets`, `shareholdersEquity` | `String` | $\text{Margin} \times \text{Asset Turnover} \times \text{Equity Multiplier}$ | Deconstructs ROE into operating margin efficiency, asset utilization, and financial leverage. |
| `debtToEquity` | `totalLiabilities`, `totalStockholdersEquity` | `double` | $\frac{\text{Total Liabilities}}{\text{Stockholders' Equity}}$ | Evaluates capital structure solvency against sector leverage thresholds. |
| `freeCashFlow` | `operatingCashFlow`, `capitalExpenditures` | `double` | $\text{Operating Cash Flow} - \text{CapEx}$ | Computes discretionary cash available for debt repayment, dividends, or reinvestment. |
| `profitMargin` | `income`, `totalRevenue` | `double` | $\left(\frac{\text{Net Income}}{\text{Total Revenue}}\right) \times 100$ | Calculates baseline operating or net profitability percentage. |
| `percentageGrowth` | `current`, `previous` | `double` | $\left(\frac{\text{Current} - \text{Previous}}{\text{Previous}}\right) \times 100$ | Measures YoY or QoQ revenue and balance sheet item expansion. |
| `cagr` | `beginningValue`, `endingValue`, `periods` | `double` | $\left[\left(\frac{\text{Ending}}{\text{Beginning}}\right)^{\frac{1}{\text{Periods}}} - 1\right] \times 100$ | Calculates annualized multi-year compound growth across fiscal cycles. |

---

## Multi-Tenant Data Isolation Protocol

All corporate documents uploaded through `/api/documents` undergo parsing via `PagePdfDocumentReader` and `TokenTextSplitter`. Every chunk is stamped with the authenticated user's ID before insertion into `vector_store`:

```json
{
  "company": "NVIDIA",
  "document": "NVDA-FY2024-10K.pdf",
  "year": 2024,
  "chunk_index": 12,
  "uploaded_by": "b8f3214e-953b-48ae-8b29-e137b7e51c89"
}
```

Every RAG vector query and catalog aggregation enforces:
```sql
WHERE metadata->>'uploaded_by' = :authenticatedUserId
```

---

## Cache Invalidation Strategy

```mermaid
flowchart TB
    subgraph ReadPath["Read Path: Cache-Aside Tear Sheet Lookup"]
        Req([GET /api/tearsheet<br/>NVDA • FY2024]) --> Key["Build Scoped Key<br/>finsight:tearsheet:{userId}:nvda:2024"]
        Key --> Lookup{"Redis GET"}
        Lookup -->|"Cache Hit (< 20ms)"| Hit(["Return Cached JSON Tear Sheet"])
        Lookup -->|"Cache Miss"| RAG["Query pgvector (topK=3)<br/>WHERE uploaded_by = userId"]
        RAG --> MCP["Invoke MCP Tools (:8081)<br/>Quotes, News, Z-Score, DuPont"]
        MCP --> LLM["Synthesize Structured Tear Sheet"]
        LLM --> Store["Redis SETEX (TTL: 6h)"]
        Store --> Hit
    end

    subgraph WritePath["Write / Eviction Path: Catalog Mutation"]
        Mut(["DELETE /api/companies/nvda<br/>or New Filing Upload"]) --> Catalog["CompanyCatalogService<br/>Remove / Update Vectors in pgvector"]
        Catalog --> Scan["SCAN Keys Matching<br/>finsight:tearsheet:{userId}:nvda:*"]
        Scan --> Del["Redis DEL Matched Keys<br/>(Prevent Stale Financial Data)"]
    end

    Del -.->|"Invalidates"| Lookup
```

### Why This Layout Works Well on GitHub
* **Dual-Path Clarity:** Separates the **Read Path** (`GET` → `pgvector` → MCP → LLM → `SETEX` 6h TTL) from the **Write/Eviction Path** (`CompanyCatalogService` deletion/update → pattern invalidation) inside clean subgraphs.
* **Accurate Redis Semantics:** Uses `SCAN` + `DEL` for pattern eviction (`finsight:tearsheet:{userId}:{company}:*`) and `SETEX` with the 6-hour TTL, matching production Redis best practices.

---

## License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.
