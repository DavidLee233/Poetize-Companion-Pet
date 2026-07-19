# AGENT

## Project Scope

This repository is a single GitHub monorepo for a multi-client companion community application. It includes:

- Java 17 backend services
- Web main site
- Web admin console
- Windows desktop client
- Android client
- Docker and NAS deployment assets

## Mandatory Principles

1. Keep all core code in this single repository. Do not split major app code into separate repos.
2. Keep the stack fixed:
   - Backend: Java 17 + Spring Boot
   - Web: Vue 3 + Element Plus
   - Windows: Tauri + Vue 3
   - Android: Kotlin + Jetpack Compose
3. Treat `G:\poetize` as a backend migration reference only. Do not copy old frontend code as the final implementation.
4. Keep the delivery order fixed: backend and Web first, then desktop, then Android.
5. Make every implementation compatible with Docker and NAS deployment first.
6. For every new feature, explain affected clients, APIs, deployment impact, and test scope.
7. Any paid features, membership tiers, or pet capability upgrades must be enforced by backend entitlement logic, not frontend-only checks.
8. Keep shared protocols, API contracts, and environment variable docs in `shared/` or `docs/`.
9. Prefer user-friendly, lightweight, clear, and low-maintenance solutions. Do not add heavy dependencies for novelty.
10. Use UTF-8 for frontend, backend, scripts, SQL, config, and documentation files.
11. Do not introduce any garbled text, broken encoding, mojibake, or unreadable characters in any file.
12. Before finishing work that touches Chinese copy, comments, API messages, seed data, or docs, verify the text renders correctly.

## Development Flow

1. Read `RULES.md` and the related module docs before changing code.
2. Update `shared/openapi/openapi.yaml` or the related API docs when an interface changes.
3. Update deployment docs when deployment behavior changes.
4. Run at least a minimal build or static validation before closing a task.

## Directory Ownership

- `server/`: unified APIs and core business logic
- `web-app/`: public user-facing site
- `web-admin/`: admin management console
- `desktop-app/`: Windows desktop client
- `android-app/`: Android client
- `shared/`: shared contracts and conventions
- `deploy/`: Compose, Nginx, and environment configuration
- `docker/`: image build definitions
- `docs/`: architecture and deployment docs
- `scripts/`: local development and operations helpers
