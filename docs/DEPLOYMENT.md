# Deployment Guide

Deploy PostgreSQL, Redis, Qdrant, and FastAPI backend using Docker Compose:
```bash
docker compose -f deployment/docker/docker-compose.yml up -d --build
```
Configure reverse proxy TLS (HTTPS via Caddy or Nginx) in front of port `8000` before pointing the Android app to your domain.
