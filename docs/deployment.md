# SubmitCheck Production Deployment & Operations Guide

## 1. Full-Stack Docker Deployment (Windows, macOS, Linux)

Build and run the complete stack (PostgreSQL 16, Redis 7, MinIO S3 storage, Spring Boot backend, and Nginx SPA frontend):

```bash
cp .env.example .env
# Edit .env and set strong POSTGRES_PASSWORD, S3_SECRET_KEY, and a 64+ char JWT_SECRET
docker compose --profile full up -d --build
```

- Web UI: `http://localhost:8081`
- API & OpenAPI Docs: `http://localhost:8080/swagger-ui.html`
- Health Probe: `http://localhost:8080/actuator/health`

## 2. Production Security Checklist

1. **TLS / HTTPS:** Terminate TLS at a reverse proxy (Caddy, Nginx, or Cloud Load Balancer) and set `CORS_ALLOWED_ORIGINS` strictly to your HTTPS origin.
2. **JWT Secret Rotation:** Generate a random 64-byte `JWT_SECRET` using `openssl rand -hex 64` (never use the default dev secret).
3. **Private Storage:** Keep MinIO/S3 buckets private (`anonymous set none`) and restrict IAM credentials to `GetObject`, `PutObject`, and `DeleteObject` on the dedicated bucket.
4. **Malware Scanning (ClamAV):** Run `clamav/clamav:stable` on the internal network and set `CLAMAV_ENABLED=true`, `CLAMAV_HOST=clamav`, `CLAMAV_PORT=3310`.
5. **Rate Limiting:** Enabled by default via `RateLimitingFilter` (`RATE_LIMIT_AUTH_RPM=30`, `RATE_LIMIT_API_RPM=180`).
6. **AI Privacy Policy:** Keep `SUBMITCHECK_AI_ENABLED=false` unless your institution has approved an external AI data-processing agreement; user-level opt-in remains required regardless.

## 3. Observability

- **Correlation IDs:** Every request receives an `X-Request-Id` header and emits structured access logs (`http_request requestId=... method=... path=... status=... durationMs=...`).
- **Health Checks:** Container `HEALTHCHECK` probes `/actuator/health` every 15 seconds.
- **Database Migrations:** Flyway applies versioned migrations (`V1`–`V3`) automatically on boot with `ddl-auto: validate`.
