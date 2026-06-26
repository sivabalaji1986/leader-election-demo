# App-A → App-B single-owner demo

A runnable local testbed proving the design: **many App-A instances, but only one holds the single connection to App-B.** Traffic that lands on any other instance is forwarded to the owner and the response is routed back to the right customer.

Stack: **Spring Boot + Redis (Redisson lock for election, Redis pub/sub for forwarding).**

## Why this project exists

The motivating problem comes from a real constraint. **App-A** is a customer-facing service exposed over WebSocket with no connection limit, so it has to scale horizontally — you run many instances (4, 6, more) behind a load balancer to absorb customer traffic. But App-A depends on **App-B**, and App-B accepts **only one connection at any time**. Those two facts collide: if every App-A instance opened its own connection to App-B, all but one would be rejected, and since a customer's WebSocket can land on any instance, you can't simply designate one box up front and route everyone there.

This project is a small, runnable reference implementation of the pattern that reconciles the two: **elect a single leader among the App-A instances to own the one connection to App-B, and forward traffic from every other instance to that leader**, routing the response back to the instance (and customer) it came from. It exists to make that pattern concrete and observable — you can start several instances locally, watch exactly one become leader, send traffic through any instance, kill the leader and see another take over, and view all of it live through the bundled monitor. It doubles as a teaching aid: the README's deep-dive walks through how the Redis/Redisson lock actually elects and re-elects a leader.

**Scope / non-goals.** This is a demonstration and learning tool, not a production system. App-B is a mock that only enforces the single-connection rule and echoes back; there is deliberately minimal retry/backoff, no auth, no persistence, and a single Redis (a single point of failure). The "Notes & caveats" section at the end lists what you'd harden for real use.

## How it works

```
Customer ──WS──> App-A (any instance) ──Redis pub/sub──> App-A LEADER ──WS──> App-B (single conn)
   ▲                                                                              │
   └──────────────── reply routed back by corrId + originInstanceId ◀────────────┘
```

- **Election** — every App-A instance tries to grab one Redisson lock (`app-b-leader-lock`). The holder is the leader and the only one that opens the App-B WebSocket. The watchdog renews the lease while the JVM lives; if the leader dies, the lease expires (~`leader-lease-ms`) and another instance takes over and reconnects.
- **Forwarding** — an instance that receives a customer message tags it with a `corrId` + its own `originInstanceId` and publishes to the shared `app-b:requests` topic. Only the leader consumes it and sends to App-B.
- **Return path** — the leader remembers `corrId → originInstanceId`, and when App-B responds it publishes to that instance's private `app-a:reply:<instanceId>` topic. The origin instance looks up `corrId → customer session` and writes back over the customer's WebSocket.

## Prerequisites

- JDK 17+
- Maven 3.8+
- Docker (for Redis)
- A WebSocket client for testing — [`wscat`](https://github.com/websockets/wscat) (`npm i -g wscat`) or [`websocat`](https://github.com/vi/websocat)

## Project layout

```
leader-election-demo/
├── docker-compose.yml         # Redis
├── docker-compose.lb.yml      # optional Nginx load balancer (port 8080)
├── lb/nginx.conf              # LB config: round-robins ports 8081-8086
├── run-mock-app-b.sh           # start the App-B stand-in (port 9000)
├── run-app-a.sh                # start one App-A instance: ./run-app-a.sh <port> <id>
├── run-monitor.sh             # start the live Redis monitor UI (port 8090)
├── mock-app-b/                 # WebSocket server that allows ONLY ONE connection
├── app-a/                     # the real service: election + forwarding + routing
├── monitor/                   # web UI: live pub/sub stream + leader/lock status
└── docs/images/               # screenshots used in this README
```

## Run it

Open separate terminals.

**1. Start Redis**
```bash
docker compose up -d redis
```
![Starting Redis](docs/images/01-start-redis.png)

**2. Start mock App-B** (accepts a single connection on `ws://127.0.0.1:9000/app-b`)
```bash
./run-mock-app-b.sh
```
![Mock App-B started on port 9000](docs/images/02-start-mock-app-b.png)

**3. Start App-A instances** (each in its own terminal). Run as many as you like on ports `8081`–`8086` (the bundled Nginx config covers that range):
```bash
./run-app-a.sh 8081 app-a-1
./run-app-a.sh 8082 app-a-2
./run-app-a.sh 8083 app-a-3
# optional, up to:
./run-app-a.sh 8084 app-a-4
./run-app-a.sh 8085 app-a-5
./run-app-a.sh 8086 app-a-6
```
Exactly one will log `====> BECAME LEADER` and connect to App-B. The mock App-B logs `ACCEPTED single connection`. The rest wait as followers.

The first instance wins the lock, becomes leader, and connects to App-B:

![app-a-1 becomes leader and connects to App-B](docs/images/03-start-app-a-1-leader.png)

The next instances find the lock taken and wait as followers (`Waiting to become leader...`):

![app-a-2 starts as a follower](docs/images/04-start-app-a-2-follower.png)

**4. Start the load balancer** (optional but recommended — single entry point on port 8080). Run this *after* the App-A instances are up:
```bash
docker compose -f docker-compose.lb.yml up
```
Nginx round-robins each new connection across whatever instances are running on `8081`–`8086`. Customers now connect to one stable address: `ws://127.0.0.1:8080/ws/customer`.

![Nginx load balancer started on port 8080](docs/images/06-start-load-balancer.png)

> The `Found orphan containers ([leader-demo-redis])` warning is harmless — Redis belongs to the same Compose project but isn't defined in this file. Don't pass `--remove-orphans` (it would stop Redis).

**5. Start the monitor** (optional — watch the Redis traffic live in a browser):
```bash
./run-monitor.sh
```
![Monitor started on port 8090](docs/images/07-start-monitor.png)

Open `http://127.0.0.1:8090`. You'll see two things update in real time:
- **Leader & lock** — the current leader instance-id, whether the lock is held, its TTL counting down and being renewed by the watchdog, and the raw Redisson owner token.
- **Redis pub/sub stream** — every `REQUEST` (on `app-b:requests`), every `REPLY` (on `app-a:reply:<instance>`), and Redisson lock notifications, as they happen.

![Monitor UI: app-a-1 is leader, with the live pub/sub stream](docs/images/11-monitor-leader-app-a-1.png)

Send a message through the LB and watch a `request` then a `reply` row appear; kill the leader and watch the leader name change and the lock TTL reset. This is the same information you can inspect by hand with `redis-cli` (see below) — just rendered live.

## The four tests that prove the design

**Test 1 — forwarding works through the load balancer.**
Connect a customer through the LB and send a message:
```bash
wscat -c ws://127.0.0.1:8080/ws/customer
> hello
< {"servedByInstance":"app-a-2","leaderInstance":"app-a-1","appBResponse":"App-B processed: hello","corrId":"..."}
```
The reply tells you exactly what happened: `servedByInstance` is the instance the LB routed you to, `leaderInstance` is the one that actually holds the App-B connection, and `appBResponse` is what App-B sent back. Open several connections through the LB — you'll be spread across different `servedByInstance` values, but `leaderInstance` stays the same and every reply is correct. **Whenever `servedByInstance` differs from `leaderInstance`, you've just watched the forwarding path work.**

When the LB happens to route you to the leader, `servedByInstance` and `leaderInstance` match:

![Request served directly by the leader](docs/images/08-request-served-by-leader.png)

When it routes you to a follower, they differ — here `app-a-2` served the customer but `app-a-1` (the leader) is the one that talked to App-B:

![Request forwarded from a follower to the leader](docs/images/09-request-forwarded-via-follower.png)

> Tip: to target a *specific* instance deterministically (e.g. to force-test a known follower), skip the LB and connect straight to its port, e.g. `ws://127.0.0.1:8082/ws/customer`.

**Test 2 — App-B only ever has one connection.**
Check the mock App-B terminal: a single `ACCEPTED single connection` and no others. No matter how many App-A instances are up (up to 6 here), App-B still shows exactly one connection.

**Test 3 — failover.**
Kill the leader process (Ctrl-C in its terminal). Within ~`leader-lease-ms` (default 10s) another instance logs `BECAME LEADER` and connects; mock App-B logs the old connection closing and a new one accepted. Re-run Test 1 through the LB — traffic resumes, and you'll see the new `leaderInstance` in the response.

In this run the leader changed mid-session — the same follower (`app-a-3`) served both messages, but `leaderInstance` flipped from `app-a-1` to `app-a-2` after the original leader was killed:

![After failover the leader changes from app-a-1 to app-a-2](docs/images/12-failover-leader-changes.png)

The monitor confirms it: the new leader is `app-a-2`, with a freshly renewing lock TTL:

![Monitor after failover: app-a-2 is now leader](docs/images/13-monitor-after-failover-app-a-2.png)

**Test 4 — the constraint is real.**
While the leader is connected, the design guarantees no second App-A dials App-B. If you want to see App-B enforce it directly, point a raw client at App-B while it's occupied:
```bash
wscat -c ws://127.0.0.1:9000/app-b
# closes immediately with code 4090 "App-B already has an active connection"
```
![App-B rejects a second connection with code 4090](docs/images/10-app-b-rejects-second-connection.png)

## Configuration (env vars or `app-a/src/main/resources/application.yml`)

| Setting | Env var | Default |
|---|---|---|
| HTTP/WS port | `SERVER_PORT` | 8081 |
| Instance id | `APP_INSTANCE_ID` | `app-a-<port>` |
| Redis address | `APP_REDIS_ADDRESS` | `redis://127.0.0.1:6379` |
| App-B URL | `APP_APP_B_URL` | `ws://127.0.0.1:9000/app-b` |
| Leader lease (ms) | `APP_LEADER_LEASE_MS` | 10000 |

Monitor: `MONITOR_REDIS_HOST` / `MONITOR_REDIS_PORT` (default `127.0.0.1:6379`); UI on port `8090`.

## Inspecting Redis by hand

The monitor UI just renders what you can also see directly:

```bash
# Forwarding messages (requests + per-instance replies), live:
docker exec -it leader-demo-redis redis-cli PSUBSCRIBE 'app-b:*' 'app-a:reply:*'

# The leader lock: who holds it and how long until it expires (watch it renew):
docker exec -it leader-demo-redis redis-cli PTTL  app-b-leader-lock
docker exec -it leader-demo-redis redis-cli HGETALL app-b-leader-lock
docker exec -it leader-demo-redis redis-cli GET    app-b:leader:current   # leader instance-id

# Everything hitting Redis (lock renewals, publishes, the lot):
docker exec -it leader-demo-redis redis-cli MONITOR
```

## How leader election works (in depth)

The instances **never talk to each other.** Every bit of coordination goes through Redis. "Electing a leader" is just a race to own one Redis key, and Redis's single-threaded execution is the referee.

### The cast: Redis, Redisson, Lettuce, Lua

- **Redis** — the in-memory data store every instance connects to. Crucially, Redis executes commands (and Lua scripts) on a **single thread, one at a time, to completion**. That serialization is the whole basis of the lock's correctness.
- **Redisson** — a *high-level* Redis client for Java. Instead of raw commands it gives you distributed objects: `RLock`, `RTopic`, `RBucket`, `RMap`, etc. App-A uses Redisson's `RLock` for election and `RTopic` for forwarding. Redisson implements these by sending Redis the right commands under the hood.
- **Lettuce** — a *low-level* Redis driver (the default under Spring Data Redis). It just sends raw Redis commands. The `monitor` module uses Lettuce because it only needs to subscribe to channels and read keys — it deliberately avoids Redisson so it has no dependency on App-A's classes.
- **Lua script** — a small program Redis runs **server-side and atomically** via the `EVAL` command. Redisson uses Lua whenever an operation needs a conditional, multi-step "check, then act" to happen as one indivisible unit (locks, compare-and-set). Simple one-shot operations (`PUBLISH`, `SET`, `GET`) are sent as plain commands, no Lua.

> Rule of thumb for "does Redisson use Lua here?": if a single native Redis command does the job safely → plain command; if it needs "look at state, then decide" with no one slipping in between → Lua script.

### The shared object

One key: `app-b-leader-lock`. It's a Redis **hash** whose field is the *owner token* (`<redissonClientUUID>:<threadId>`) and whose value is a reentry counter. The key carries a **TTL** = the lease (`APP_LEADER_LEASE_MS`, default 10s). **Owning that key = being the leader.** In code this is `redisson.getLock("app-b-leader-lock")` driven by `LeadershipManager.runElection()` calling `lock.lockInterruptibly()`.

### Acquiring — atomic, so there are no ties

When an instance calls `lock()`, Redisson does **not** send a plain `SET`. It sends one **Lua script** via `EVAL`, which Redis runs start-to-finish with nothing interleaved:

```lua
if redis.call('EXISTS', KEYS[1]) == 0 then
    redis.call('HSET',    KEYS[1], ownerToken, 1)   -- claim it
    redis.call('PEXPIRE', KEYS[1], leaseMs)         -- with a 10s lease
    return nil                                       -- success
elseif redis.call('HEXISTS', KEYS[1], ownerToken) == 1 then
    redis.call('HINCRBY',  KEYS[1], ownerToken, 1)  -- reentrant, already mine
    redis.call('PEXPIRE',  KEYS[1], leaseMs)
    return nil                                       -- success
else
    return redis.call('PTTL', KEYS[1])               -- owned by someone else; here's the wait
end
```

If three instances fire this "at the same time," their scripts arrive over three separate connections but Redis **serializes** them into one order and runs them one at a time. The first finds the key absent and claims it (returns `nil` = success) → it becomes leader and opens the App-B connection. The others, microseconds later, find the key already exists and get back the TTL. **Exactly one winner, always** — because no second script can begin until the first has fully finished creating the key. Who wins is just network timing, and that's fine: we only need *one* leader, not a *specific* one.

### Waiting — losers don't busy-spin

A loser doesn't loop hammering Redis. Redisson subscribes it to a notification channel, `redisson_lock__channel:app-b-leader-lock`, and parks the thread until **either** a message arrives on that channel **or** the TTL elapses — then it retries the acquire script. So a waiter wakes up at exactly the two moments worth retrying: the lock was released, or it may have expired.

### Case A — the same instance stays/gets re-elected (the watchdog)

A 10s lease would cost a healthy leader its crown after 10s. So Redisson runs a **watchdog**: a background timer that, about every `lease/3` (~3s), runs another tiny Lua script — *"if I still own this key, `PEXPIRE` it back to the full lease."* While the leader's JVM is alive and reachable, its TTL is continually bumped and never hits zero, so **the same instance keeps the lock indefinitely** — it is effectively re-elected every few seconds without any contest. (This is the TTL you see bouncing back up in the monitor / via `PTTL`.) The waiting instances stay parked the whole time.

### Case B — a different instance gets elected (handoff & failover)

The key is released two ways, and a parked waiter then wins the next acquire:

- **Graceful shutdown** — `LeadershipManager.stop()` triggers `unlock()`, whose Lua script decrements the counter, `DEL`s the key, and `PUBLISH`es on `redisson_lock__channel:app-b-leader-lock`. Waiters wake immediately, re-run the acquire script, and one wins. Handoff is near-instant. The old leader also clears `app-b:leader:current` (via a `compareAndSet` Lua, "delete only if it's still mine").
- **Crash / `kill -9`** — there's no unlock, but the watchdog dies too, so nobody renews the TTL. Redis **auto-expires** the key when the lease runs out. The waiters were already waiting on that TTL, so they retry and one wins. Failover takes up to the remaining lease (~10s; lower `APP_LEADER_LEASE_MS` for faster).

In both cases the new leader's `becomeLeader()` opens a fresh single connection to App-B, and `app-b:leader:current` flips to its instance-id — which is what the monitor shows.

### Why it's safe (and the caveat)

The "never two leaders" guarantee comes entirely from Redis executing each Lua script atomically on one thread — there's no consensus protocol between the App-A instances; Redis is the sole arbiter. The trade-off is that this single Redis is a single source of truth (and a single point of failure). Setups that can't tolerate that use multiple independent Redis nodes with the Redlock algorithm; for one Redis, this `RLock` approach is the standard, correct pattern.

### Watch it happen

`redis-cli MONITOR` while starting/killing instances shows the whole story: repeated `EVAL` calls (acquire + renew scripts), the `app-b-leader-lock` hash with its `PEXPIRE`, a `SUBSCRIBE` from each waiter, and a `PUBLISH` at the moment of handoff. The monitor UI (port 8090) renders the same thing visually.

## Notes & caveats (intentionally simple for a demo)

- **In-flight loss on failover:** requests held by the old leader at the instant it dies are lost. In production add client-side timeouts + retries keyed on `corrId`, and make App-B operations idempotent.
- **`requestOrigin` map** on the leader has no TTL here; add one so entries can't leak if App-B never responds.
- **Reconnect/backoff** to App-B is minimal — a new leader connects once. Production should retry with backoff.
- **Load balancer** (`docker-compose.lb.yml` + `lb/nginx.conf`) is a plain round-robin Nginx over ports 8081-8086. No sticky sessions are needed: any instance can serve any customer because requests are forwarded to the leader and replies are routed back by `corrId`. It reaches the host-run instances via `host.docker.internal` (works on Docker Desktop; the compose file adds a `host-gateway` mapping for native Linux).
- **Failover speed** is governed by the lock lease (watchdog). Lower `APP_LEADER_LEASE_MS` for snappier failover at the cost of more renewals.
