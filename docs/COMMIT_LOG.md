# Commit Log

## 2026-06-26 — chore: add Redis service for local coordination

**File:** `docker-compose.yml`
**What:** Runs a single Redis 7 container on port 6379.
**Why:** Backs leader election and pub/sub forwarding.

## 2026-06-26 — chore: add root Maven parent POM

**File:** `pom.xml`
**What:** Aggregates the app-a, mock-app-b and monitor modules on Java 17 / Spring Boot 3.2.5.
**Why:** Single multi-module build for the whole demo.

## 2026-06-26 — chore: add .gitignore for build output and OS files

**File:** `.gitignore`
**What:** Ignores target/, *.class, *.jar, IDE folders and OS files like .DS_Store.
**Why:** Keep Maven build output and local cruft out of version control.

