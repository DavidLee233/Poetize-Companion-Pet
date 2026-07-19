# RULES

## Stack And Architecture Restrictions

1. Do not introduce frontend or desktop solutions that conflict with the approved stack.
2. Do not use Electron for the Windows client.
3. Do not add new Vue2 production pages. All new frontend work must use Vue3.
4. Do not let multiple clients implement unstable APIs independently before the contracts are settled.
5. Do not introduce microservices, Kafka, Elasticsearch, or complex orchestration in phase one.

## Encoding And Text Restrictions

1. Do not introduce any garbled text in frontend, backend, scripts, SQL, config, or documentation files.
2. Do not commit mojibake, broken transcoding output, unreadable placeholder characters, or damaged multilingual text.
3. Use UTF-8 as the default encoding for source code, config, scripts, SQL, and Markdown files.
4. After changing Chinese copy, comments, API error messages, or seed data, verify that the text still renders correctly before continuing.

## Configuration And Security Restrictions

1. Do not hardcode production configuration, database connections, mail secrets, or SMS secrets in source code.
2. Do not hardcode production API addresses in the frontend. Use environment variables or reverse proxy configuration.
3. Do not enforce membership logic only through frontend visibility checks. Backend authorization must decide access.
4. Do not expose random public ports for Web, admin, or API services. Use a unified Nginx entry.
5. Do not skip admin-side security controls. Leave room for rate limiting, role isolation, and auditing.

## Storage And Deployment Restrictions

1. Do not store uploads in a container temporary layer. Use mounted volumes.
2. Do not move forward without a database migration, backup, and restore path.
3. Do not hardcode local machine paths into runtime behavior.
4. Do not add runtime dependencies that cannot be containerized with Docker.
5. Do not continue multi-client integration work when shared API documentation is missing.

## Repository Restrictions

1. Do not keep unexplained duplicate implementations or multiple code paths for the same feature in the monorepo.
2. Do not copy and paste shared logic across modules when it should be extracted.
3. Update documentation and all affected modules when an API contract changes.
