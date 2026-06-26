# Commit Log

## 2026-06-26 — docs: add project README

**File:** `README.md`
**What:** Full documentation: purpose, run guide, tests, monitor and election deep-dive with screenshots.
**Why:** Explain why the project exists and how to run and understand it.

## 2026-06-26 — docs: add screenshot - monitor after failover

**File:** `docs/images/13-monitor-after-failover-app-a-2.png`
**What:** Monitor UI showing app-a-2 as the new leader.
**Why:** Illustrate Test 3 failover in the monitor.

## 2026-06-26 — docs: add screenshot - failover leader change

**File:** `docs/images/12-failover-leader-changes.png`
**What:** wscat showing leaderInstance change after the leader was killed.
**Why:** Illustrate Test 3 failover.

## 2026-06-26 — docs: add screenshot - monitor with app-a-1 leader

**File:** `docs/images/11-monitor-leader-app-a-1.png`
**What:** Monitor UI showing app-a-1 as leader and the live stream.
**Why:** Illustrate the monitor section.

## 2026-06-26 — docs: add screenshot - App-B rejects second connection

**File:** `docs/images/10-app-b-rejects-second-connection.png`
**What:** wscat to App-B closing with code 4090.
**Why:** Illustrate Test 4 single-connection constraint.

## 2026-06-26 — docs: add screenshot - request forwarded via follower

**File:** `docs/images/09-request-forwarded-via-follower.png`
**What:** wscat reply where servedByInstance differs from leaderInstance.
**Why:** Illustrate Test 1 forwarding path.

## 2026-06-26 — docs: add screenshot - request served by leader

**File:** `docs/images/08-request-served-by-leader.png`
**What:** wscat reply where servedByInstance equals leaderInstance.
**Why:** Illustrate Test 1 hitting the leader.

## 2026-06-26 — docs: add screenshot - start monitor

**File:** `docs/images/07-start-monitor.png`
**What:** Terminal showing the monitor starting on 8090.
**Why:** Illustrate run step 5 in the README.

## 2026-06-26 — docs: add screenshot - start load balancer

**File:** `docs/images/06-start-load-balancer.png`
**What:** Terminal showing the Nginx LB starting on 8080.
**Why:** Illustrate run step 4 in the README.

## 2026-06-26 — docs: add screenshot - app-a-3 follower

**File:** `docs/images/05-start-app-a-3-follower.png`
**What:** Terminal showing app-a-3 waiting as a follower.
**Why:** Spare asset for the follower state.

## 2026-06-26 — docs: add screenshot - app-a-2 follower

**File:** `docs/images/04-start-app-a-2-follower.png`
**What:** Terminal showing app-a-2 waiting as a follower.
**Why:** Illustrate run step 3 (follower) in the README.

## 2026-06-26 — docs: add screenshot - app-a-1 becomes leader

**File:** `docs/images/03-start-app-a-1-leader.png`
**What:** Terminal showing app-a-1 winning the lock and connecting to App-B.
**Why:** Illustrate run step 3 (leader) in the README.

## 2026-06-26 — docs: add screenshot - start mock App-B

**File:** `docs/images/02-start-mock-app-b.png`
**What:** Terminal showing mock App-B starting on 9000.
**Why:** Illustrate run step 2 in the README.

## 2026-06-26 — docs: add screenshot - start Redis

**File:** `docs/images/01-start-redis.png`
**What:** Terminal showing docker compose starting Redis.
**Why:** Illustrate run step 1 in the README.

## 2026-06-26 — docs: add git-commit skill

**File:** `.claude/skills/git-commit/SKILL.md`
**What:** File-by-file commit workflow with a docs/COMMIT_LOG.md entry per commit.
**Why:** Standardize how changes are committed for this project.

## 2026-06-26 — feat: add monitor web UI

**File:** `monitor/src/main/resources/static/index.html`
**What:** Leader/lock panel plus a live pub/sub log.
**Why:** Visualize election and forwarding in a browser.

## 2026-06-26 — feat: poll leader lock state for the monitor

**File:** `monitor/src/main/java/com/example/monitor/LockPoller.java`
**What:** Reads the leader key and lock TTL once a second.
**Why:** Show current leader and watchdog renewal.

## 2026-06-26 — feat: stream Redis pub/sub to the browser

**File:** `monitor/src/main/java/com/example/monitor/RedisListenerConfig.java`
**What:** Lettuce listener on request, reply and lock channels.
**Why:** Surface forwarding traffic live.

## 2026-06-26 — feat: add /stream SSE endpoint

**File:** `monitor/src/main/java/com/example/monitor/StreamController.java`
**What:** Registers a new emitter per browser.
**Why:** Source for the browser EventSource.

## 2026-06-26 — feat: add SSE fan-out for monitor clients

**File:** `monitor/src/main/java/com/example/monitor/MonitorStream.java`
**What:** Tracks SseEmitters and broadcasts events.
**Why:** Push live updates to connected browsers.

## 2026-06-26 — feat: add monitor entrypoint

**File:** `monitor/src/main/java/com/example/monitor/MonitorApplication.java`
**What:** Main class with scheduling enabled.
**Why:** Bootstraps the monitor.

## 2026-06-26 — feat: add monitor configuration

**File:** `monitor/src/main/resources/application.yml`
**What:** Sets server port 8090 and Redis host/port.
**Why:** Runtime config for the monitor.

## 2026-06-26 — chore: add monitor module POM

**File:** `monitor/pom.xml`
**What:** Depends on Spring Web and Spring Data Redis (Lettuce).
**Why:** Build the live monitor viewer.

## 2026-06-26 — feat: enforce single connection in mock App-B

**File:** `mock-app-b/src/main/java/com/example/mockappb/SingleConnectionHandler.java`
**What:** Accepts one connection, rejects others with code 4090, echoes requests.
**Why:** Reproduce the real App-B one-connection constraint.

## 2026-06-26 — feat: register /app-b WebSocket handler

**File:** `mock-app-b/src/main/java/com/example/mockappb/AppBWebSocketConfig.java`
**What:** Maps the /app-b endpoint.
**Why:** Endpoint that App-A connects to.

## 2026-06-26 — feat: add mock App-B entrypoint

**File:** `mock-app-b/src/main/java/com/example/mockappb/MockAppBApplication.java`
**What:** Main class for the stand-in.
**Why:** Bootstraps mock App-B.

## 2026-06-26 — feat: add mock App-B configuration

**File:** `mock-app-b/src/main/resources/application.yml`
**What:** Sets server port 9000 and logging.
**Why:** Runtime config for the stand-in.

## 2026-06-26 — chore: add mock-app-b module POM

**File:** `mock-app-b/pom.xml`
**What:** Depends on Spring Boot WebSocket.
**Why:** Build the App-B stand-in.

## 2026-06-26 — feat: forward requests to leader and route replies back

**File:** `app-a/src/main/java/com/example/appa/transport/ForwardingService.java`
**What:** Uses Redis topics plus a correlation map.
**Why:** Cross-instance request and response routing.

## 2026-06-26 — feat: add inter-instance message envelope

**File:** `app-a/src/main/java/com/example/appa/transport/Envelope.java`
**What:** Request/reply DTO carrying corrId, origin and leader id.
**Why:** Define the pub/sub payload format.

## 2026-06-26 — feat: add Redisson leader election and App-B ownership

**File:** `app-a/src/main/java/com/example/appa/leader/LeadershipManager.java`
**What:** Acquires, holds and releases the lock and publishes the leader key.
**Why:** Guarantee exactly one App-B owner with failover.

## 2026-06-26 — feat: add single App-B WebSocket client

**File:** `app-a/src/main/java/com/example/appa/appb/AppBClient.java`
**What:** Leader-only connect, send and receive to App-B.
**Why:** Hold the one upstream connection.

## 2026-06-26 — feat: handle customer sessions and reply routing

**File:** `app-a/src/main/java/com/example/appa/customer/CustomerWebSocketHandler.java`
**What:** Tags requests with a corrId and delivers enriched replies (servedBy/leader).
**Why:** Own customer sessions and route responses back.

## 2026-06-26 — feat: register customer WebSocket endpoint

**File:** `app-a/src/main/java/com/example/appa/config/CustomerWebSocketConfig.java`
**What:** Maps the /ws/customer handler.
**Why:** Customer-facing entry point on every instance.

## 2026-06-26 — feat: configure Redisson client

**File:** `app-a/src/main/java/com/example/appa/config/RedissonConfig.java`
**What:** Defines a RedissonClient with JSON codec and lock watchdog timeout.
**Why:** Provide the distributed lock and pub/sub backend.

## 2026-06-26 — feat: add app-a configuration properties

**File:** `app-a/src/main/java/com/example/appa/AppProperties.java`
**What:** Binds app.* settings including App-B URL and lease.
**Why:** Typed access to per-instance config.

## 2026-06-26 — feat: add app-a Spring Boot entrypoint

**File:** `app-a/src/main/java/com/example/appa/AppAApplication.java`
**What:** Main class enabling scheduling and config properties.
**Why:** Bootstraps the App-A service.

## 2026-06-26 — feat: add app-a configuration

**File:** `app-a/src/main/resources/application.yml`
**What:** Sets port, instance-id, Redis address, App-B URL and leader lease.
**Why:** Per-instance runtime configuration.

## 2026-06-26 — chore: add app-a module POM

**File:** `app-a/pom.xml`
**What:** Depends on Spring Boot WebSocket and Redisson.
**Why:** Build the leader and forwarding service.

## 2026-06-26 — chore: add run script for the monitor UI

**File:** `run-monitor.sh`
**What:** Starts the monitor web app on port 8090.
**Why:** Convenience for launching the live viewer.

## 2026-06-26 — chore: add run script for mock App-B

**File:** `run-mock-app-b.sh`
**What:** Starts the App-B stand-in on port 9000.
**Why:** Convenience for launching the upstream mock.

## 2026-06-26 — chore: add run script for an App-A instance

**File:** `run-app-a.sh`
**What:** Starts one App-A with a given port and instance-id.
**Why:** Convenience for launching instances locally.

## 2026-06-26 — feat: add Nginx config for App-A ports 8081-8086

**File:** `lb/nginx.conf`
**What:** WebSocket-aware round-robin upstream over the six instance ports.
**Why:** Spread customer connections without needing sticky sessions.

## 2026-06-26 — feat: add optional Nginx load balancer compose file

**File:** `docker-compose.lb.yml`
**What:** Brings up Nginx on port 8080 in front of the App-A instances.
**Why:** Give customers one stable entry point across instances.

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

