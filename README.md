# LLM Gateway

Enterprise-grade LLM Gateway with intelligent caching, cost tracking, and analytics dashboard.

## Features

- **Multi-tier Caching**: Redis + pgvector semantic search
- **Cost Analytics**: Track spending by model, organization, and time
- **Real-time Dashboard**: Beautiful analytics UI  
- **API Key Auth**: SHA-256 hashed authentication
- **Provider Support**: Gemini (OpenAI/Anthropic ready)

## Quick Start

### Prerequisites

- Java 20+
- Docker & Docker Compose
- Maven 3.9+

### Setup

1. **Start Infrastructure**
```bash
docker-compose up -d
```

2. **Configure Environment**
```bash
cp .env.example .env
# Edit .env and add your GEMINI_API_KEY
```

3. **Start Application**
```bash
./start.sh
```

4. **Access Dashboard**
```
http://localhost:8080
```

## Usage

### Make LLM Request

```bash
curl -H "Authorization: Bearer test-key-123" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gemini-1.5-flash",
    "messages": [{"role": "user", "content": "Hello!"}]
  }' \
  http://localhost:8080/v1/chat/completions
```

### Generate Test Data

```bash
./generate-test-data.sh
```

### Run Full Test Suite

```bash
./test-mvp.sh
```

## API Endpoints

### Proxy
- `POST /v1/chat/completions` - OpenAI-compatible chat endpoint

### Analytics  
- `GET /v1/analytics/usage` - Usage statistics
- `GET /v1/analytics/costs` - Cost breakdown
- `GET /v1/analytics/cache` - Cache performance
- `GET /v1/analytics/budget` - Budget status

## Configuration

See `.env.example` for all configuration options.

## Architecture

- **Backend**: Spring Boot 3.2
- **Database**: PostgreSQL 16 + pgvector
- **Cache**: Redis 7
- **Frontend**: Vanilla HTML + Bootstrap + Chart.js

## License

MIT
