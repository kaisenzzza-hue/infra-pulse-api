Read the specification below or jump to **Copy Markdown source** at the end. Use **Copy** on that code block to save all 21 sections as `agentless-server-monitoring-implementation.md`.

# Agentless Server Monitoring Platform

## Standard monitoring · Architecture and implementation specification

**Revision 1.1 · 28 December 2026**\
**Scope** — Standard release for an initial fleet of 5–50 Linux servers. Production rollout depends on the tests in sections 18 and 20.

| Decision | Standard release |
| - | - |
| Remote access | Existing SSH over a private VPN, with a dedicated read-only account and no remote installation |
| Collection | Every 60 seconds by default, with independent service checks |
| Application | Java 21, Spring Boot and Gradle with an Angular and Tailwind CSS portal |
| Data | PostgreSQL for operational records, Prometheus for metrics and Grafana for dashboards |
| Alerts | Prometheus rules, Alertmanager routing, in-app incidents and Telegram notifications |
| Deployment | Docker Compose on a central monitoring host behind Nginx |

[Release scope](#13-standard-release-scope) · [Health states](#412-server-health-states) · [Alert defaults](#85-alert-rules) · [Roadmap](#17-implementation-roadmap) · [Release checklist](#20-production-readiness-checklist)

---

# 1. Executive Summary

This document defines a production-oriented internal monitoring platform\
for collecting infrastructure metrics from multiple Linux servers\
without installing monitoring agents, exporters, or other monitoring\
software on those servers.

A central monitoring platform connects to each remote server over the\
private VPN using SSH public-key authentication. It executes a small,\
fixed set of read-only Linux commands and reads standard Linux `/proc`\
files. The collector parses the results, calculates rates from counter\
deltas, updates the latest metrics cache, and exposes those metrics\
through the Spring Boot Prometheus endpoint.

Prometheus scrapes the Spring Boot endpoint and stores time-series\
history. Grafana provides dashboards. PostgreSQL stores server\
inventory, configuration, collection history, alert definitions,\
incidents, and audit records. The platform can send notifications\
through the portal and Telegram.

The SSH collector measures the host. Separate checks measure whether a service answers from the monitoring network. Operators can investigate a failed application even while its server appears healthy. Prometheus evaluates thresholds, Alertmanager groups and routes alerts, and Spring Boot records incidents and delivers notifications.

No monitoring agent is installed on remote servers. Remote servers\
retain their existing SSH daemon and standard Linux utilities.

## 1.1 Goals

- Monitor multiple Linux servers from one internal platform.

- Collect CPU, memory, disk, network, uptime, and collection-health\
  metrics.

- Collect host metrics every 60 seconds by default and record the observation time for each family.

- Use VPN-only network connectivity.

- Use SSH public-key authentication.

- Avoid installing agents/exporters on existing production servers.

- Provide historical charts, alerting, incident tracking, and Telegram\
  notifications.

- Support onboarding, disabling, grouping, and decommissioning\
  servers.

- Be maintainable by an internal engineering/DevOps team.

## 1.2 Non-goals and limitations

SSH snapshots can miss short events. A 15-second Prometheus scrape does not add remote observations. Service checks continue during SSH failures when their own network path works. Show a coverage gap when a kernel, tool or account cannot provide a requested field. Keep remote commands read-only.

## 1.3 Standard release scope

The standard release must implement each module below. Operators enable checks according to host capabilities and business needs. A host can run the Linux template without running a web server or exposing new ports.

| Module | What an operator can do | Specification |
| - | - | - |
| Fleet overview | Find affected servers, top consumers and open incidents from a filtered dashboard | `11.2` |
| Inventory and templates | Register a host, test access, assign checks and see effective overrides | `5.6`, `7.4`, `11.3` |
| Resources and processes | Inspect CPU, memory, filesystems, disk I/O, network and a limited process snapshot | `4`, `6` |
| Services and availability | Separate host access, local service state and endpoint results | `4.12`, `10` |
| History and comparison | Compare hosts in the same time window and see gaps and incidents | `11.4`, `12` |
| Alerts and notifications | Tune thresholds, test delivery and follow alert history | `8`, `9` |
| Incidents and maintenance | Assign, acknowledge and resolve incidents, then review planned downtime | `9` |
| Reports | Export availability, usage, downtime and response times with coverage | `11.6` |
| Access and audit | Control operational actions and trace configuration changes | `3.6`, `7` |
| Platform health | Diagnose scheduler delays, collection failures and delivery problems | `15` |

**Later releases.** V2 can add database internals, container metrics, dependency maps, alert correlation, forecasts, centralized logs and contractual SLA reporting. V3 can add distributed collectors, high availability, tenant isolation and anomaly detection. These features do not block the standard release.

---

# 2. Architecture Overview

## 2.1 High-level architecture

```mermaid
flowchart TB
    subgraph VPN["Private VPN Network"]
        subgraph REMOTE["Existing Remote Linux Servers"]
            S1["Server 01 · Existing SSH daemon"]
            S2["Server 02 · Existing SSH daemon"]
            S3["Server 03 · Existing SSH daemon"]
            SN["Server N · Existing SSH daemon"]
        end

        subgraph CENTRAL["Central Monitoring Host"]
            NGINX["Nginx · TLS / Reverse Proxy"]
            FE["Angular Portal"]
            API["Spring Boot API · SSH Collector + Scheduler"]
            CACHE["Latest Metrics Cache · In-memory / Redis optional"]
            PG[("PostgreSQL · Inventory / Incidents / Audit")]
            PROM["Prometheus · Time-series database"]
            GRAF["Grafana · Dashboards"]
            AM["Alertmanager · Notification routing"]
            TG["Telegram Bot API"]
        end
    end

    NGINX --> FE
    NGINX --> API
    API -->|"SSH read-only commands every 60s"| S1
    API -->|"SSH read-only commands every 60s"| S2
    API -->|"SSH read-only commands every 60s"| S3
    API -->|"SSH read-only commands every 60s"| SN
    API -->|"Independent checks"| ENDPOINTS["Approved service endpoints"]
    API --> CACHE
    API --> PG
    PROM -->|"Scrape /actuator/prometheus every 15s"| API
    PROM --> AM
    AM -->|"Webhook / notification"| API
    API --> TG
    GRAF --> PROM
    FE -->|"REST API and SSE"| API
```

## 2.2 Component responsibilities

| Component | Responsibility | Persistent state |
| - | - | - |
| Angular portal | Inventory, live dashboards, incidents, reports and settings | User preferences if enabled |
| Nginx | TLS, reverse proxy, access restrictions and event streams | Certificates and configuration |
| Spring Boot API | Scheduling, access control, inventory, reports, incident lifecycle and Telegram delivery | PostgreSQL |
| SSH collector | Read approved host data in one session per run | Latest values and counter baselines in memory |
| Probe workers | Run approved service checks independently of SSH | Definitions in PostgreSQL, metrics in Prometheus |
| PostgreSQL | Inventory, templates, maintenance, rules, incidents, history and audit | Database volume |
| Prometheus | Store metric history and evaluate alert rules | Time-series volume and provisioned rules |
| Grafana | Visualize metric history | Provisioned dashboards and volume |
| Alertmanager | Group and route firing and resolved alerts | Persistent state volume |
| VPN | Provide private connectivity | VPN configuration |
| Telegram | Deliver operational messages | Delivery attempts recorded by the API |

## 2.3 Data ownership

Use one authoritative store for each type of data:

- Server configuration and lifecycle: PostgreSQL.

- Incident records and acknowledgements: PostgreSQL.

- Latest values: in-memory cache in the Spring Boot process for a\
  single-instance MVP; use Redis or a shared store if multiple API\
  replicas are introduced.

- Historical metric samples: Prometheus.

- Dashboard definitions: provisioned Grafana configuration or\
  Grafana's persistent volume.

- SSH private keys: secret mount or secret manager, never plain text\
  in PostgreSQL.

Do not write every 60-second metric sample into PostgreSQL. Prometheus\
is the time-series store.

---

# 3. Network and Security Design

## 3.1 Network topology

1. Deploy the central monitoring host inside the private infrastructure\
   or a secured cloud network.

2. Connect the central host to remote server networks through the\
   existing VPN.

3. Ensure the Spring Boot container can route to the remote VPN\
   subnets.

4. Permit SSH from the central monitoring VPN address only.

5. Do not expose remote SSH ports to the public internet.

6. Expose the user portal only through Nginx over HTTPS.

7. Keep PostgreSQL, Prometheus, Grafana, and internal API ports on\
   private Docker networks.

**Important:** A VPN route configured on the host is not automatically\
available to every Docker container. Validate routing and firewall rules\
from inside the actual collector container.

## 3.2 Port matrix

| Source | Destination | Port | Purpose |
| - | - | - | - |
| Internal users | Nginx | TCP 443 | Portal/API HTTPS |
| Nginx | Angular container | Internal HTTP | Frontend |
| Nginx | Spring Boot | Internal HTTP | API |
| Spring Boot | Remote servers | TCP 22 or configured SSH port | Agentless collection |
| Spring Boot | PostgreSQL | TCP 5432 | Metadata |
| Prometheus | Spring Boot | TCP 8080 | Metrics scrape |
| Grafana | Prometheus | TCP 9090 | Dashboard queries |
| Alertmanager | Spring Boot | Configured webhook port/path | Alert delivery |
| Probe workers | Approved endpoints and resolvers | Per approved check | Independent service checks |
| Spring Boot | Telegram API | TCP 443 outbound | Notifications |

Only publish the Nginx HTTPS port to the user network. Do not publish\
PostgreSQL, Prometheus, Grafana, or Spring Boot ports publicly.

## 3.3 SSH identity and access

Create a dedicated low-privilege account on each remote Linux server,\
for example `monitoring`.

Recommended properties

- Public-key authentication only.

- No interactive password login.

- No sudo privileges.

- No write access to application directories.

- No access to private application secrets.

- Read-only access to the required system information.

- Restrict source address to the central monitoring VPN IP.

- Verify host keys using a managed `known_hosts` file.

For stronger hardening, use an SSH forced-command wrapper and a\
restricted account. The wrapper should accept only a small set of\
predefined collection operations. Validate the exact OpenSSH\
restrictions against the target distributions before rollout.

Avoid these configurations

- Disabled SSH host-key verification.

- Private keys in source control.

- Unencrypted private keys in PostgreSQL.

- Shell commands built by concatenating server-provided strings.

- Broad `sudo NOPASSWD: ALL`.

- An unauthenticated Docker API over TCP.

## 3.4 Secret management

Choose a secret manager first. Where that is unavailable, use a protected secret mount or a dedicated service for encrypted credentials.

PostgreSQL should store a credential reference, not the private key\
itself.

For example, map `ssh_username = "monitoring"` to `credential_reference = "secret/monitoring/prod/ssh-key-01"`.

Rotate keys periodically and immediately after suspected compromise.\
Keep an auditable record of key rotation.

## 3.5 Application security

- Authenticate portal users using the organization's approved identity\
  provider or a securely managed internal identity system.

- Enforce role-based authorization: viewer, operator, administrator.

- Require CSRF protection where cookie-based authentication is used.

- Validate all server registration fields.

- Apply rate limits to sensitive administrative endpoints.

- Audit server creation, credential changes, rule changes,\
  acknowledgements, and user access.

- Restrict actuator exposure to health and Prometheus endpoints on\
  private networks.

- Keep dependencies patched and pin container image versions/digests.

- Encrypt backups and restrict access to them.

## 3.6 Permissions and audit

| Action | Viewer | Operator | Administrator |
| - | - | - | - |
| Read permitted dashboards, incidents, history and reports | Yes | Yes | Yes |
| View a process snapshot or request collection | No | Yes | Yes |
| Register and edit servers, assign approved templates and configure checks | No | Yes | Yes |
| Acknowledge, assign, investigate or resolve incidents | No | Yes | Yes |
| Manage scoped rules, silences and maintenance | No | Yes | Yes |
| Publish templates, manage credentials, users and platform settings | No | No | Yes |
| Review administrative audit history and decommission servers | No | No | Yes |

Apply permissions to the API, exports, live events and dashboard links. Enforce group scope on every requested server. Record actor, affected resource, action, outcome, UTC time and redacted changes. Operators may select an authorized credential reference without reading the private key. Keep credentials, process arguments and probe bodies out of audit records.

---

# 4. Remote Metric Collection Design

## 4.1 Collection schedule

- Default host interval is **60 seconds**.

- Scheduler starts after application readiness.

- Each server collection runs in a bounded worker pool.

- Each server must have at most one active collection at a time.

- Each SSH connection and command has a deadline.

- Collection results are timestamped.

- Prometheus scrapes the central API every 15 seconds, but the remote\
  values update only at their configured intervals.

Do not interpret a 15-second Prometheus scrape as a new remote\
measurement. It may be the same latest sample until the next successful\
SSH collection.

## 4.2 Collection flow

```mermaid
sequenceDiagram
    participant Scheduler
    participant Worker as Collection Worker
    participant DB as PostgreSQL
    participant SSH as Remote SSH
    participant Cache as Metrics Cache
    participant Prom as Prometheus

    Scheduler->>DB: Load enabled servers
    DB-->>Scheduler: Server configuration
    Scheduler->>Worker: Submit bounded collection task
    Worker->>Worker: Acquire per-server lock
    Worker->>SSH: Connect using verified host key
    Worker->>SSH: Authenticate with SSH key
    Worker->>SSH: Execute allowlisted read-only commands
    SSH-->>Worker: Raw command output
    Worker->>Worker: Parse counters and gauges
    Worker->>Worker: Calculate rates from previous counters
    Worker->>Cache: Update latest metrics and success timestamp
    Worker->>DB: Save collection result
    Worker->>Worker: Release per-server lock
    Prom->>Cache: Scrape /actuator/prometheus
    Cache-->>Prom: Current metric values
```

## 4.3 Collection stages

1. Load enabled server configuration.

2. Acquire a per-server lock or lease.

3. Create SSH client with known-host verification enabled.

4. Connect to the server VPN IP and SSH port.

5. Authenticate using the configured SSH key.

6. Execute only predefined read-only collection operations.

7. Capture stdout, stderr, exit code, and execution duration.

8. Parse the raw output.

9. Compare counter values with the previous successful sample.

10. Calculate rates using actual elapsed time.

11. Update valid observations and apply the core success policy in section 6.6.

12. Record collection success or failure.

13. Release the lock and close SSH resources.

If any required command fails, record a structured collection error.\
Apply the per-family policy in section 6.6.

## 4.4 Linux data sources

| Metric | Data source | Type |
| - | - | - |
| CPU time counters | `/proc/stat` | Counter |
| Load average | `/proc/loadavg` | Gauge |
| Memory | `/proc/meminfo` | Gauge |
| Filesystem usage | `findmnt` and/or `df` | Gauge |
| Disk I/O | `/proc/diskstats` | Counter |
| Network I/O | `/proc/net/dev` | Counter |
| Uptime | `/proc/uptime` | Gauge |
| Process summary | Fixed `ps` or `/proc` | Snapshot |
| Service health | Local and remote checks | Probe result |

Use standard Linux utilities already present on the remote host.\
Validate availability and output format during server onboarding.

## 4.5 CPU calculation

Read the aggregate `cpu` row from `/proc/stat`. It contains cumulative\
time counters.

For two samples calculate `deltaTotal = currentTotal - previousTotal` and `deltaIdle = currentIdle - previousIdle`.

Calculate CPU utilization as follows.

```text
cpu_usage_percent = 100 * (1 - deltaIdle / deltaTotal)
```

Use the aggregate and each numbered CPU row. Sum deltas of user, nice, system, idle, iowait, irq, softirq and steal once. Exclude guest fields already counted in user or nice. For this platform, `deltaIdle` includes idle and iowait. Report iowait separately. Export ratios in [0, 1] and multiply by 100 once for display. Omit invalid or nonpositive total deltas and reset changed baselines. Include user, system, idle, iowait, steal and 1/5/15-minute load averages.

## 4.6 Memory calculation

Read `/proc/meminfo`.

Recommended Linux memory utilization:

```text
used_memory_bytes = MemTotal - MemAvailable
memory_usage_percent = used_memory_bytes / MemTotal * 100
```

Use `MemAvailable`, not merely `MemFree`, because Linux uses\
otherwise-free memory for cache and buffers.

## 4.7 Filesystem calculation

Use a stable filesystem inventory and report usage per mount point.

```text
used_bytes = total_bytes - free_bytes
disk_usage_percent = 100 * used_bytes / (used_bytes + available_bytes)
```

Recommendations

- Exclude pseudo filesystems such as `proc`, `sysfs`, `tmpfs`, `devtmpfs`, and other non-persistent virtual filesystems.

- Keep each mount point as a separate time series.

- Do not sum all mount points into a single total; bind mounts and overlays can double-count storage.

- Handle mount paths containing spaces safely. Plain whitespace splitting of `df` output is not robust.

- Prefer structured `findmnt --json` output when supported, or a carefully tested escaped-output parser.

- Treat zero-sized or unavailable filesystems as a parse/collection condition rather than dividing by zero.

## 4.8 Disk I/O calculation

Read `/proc/diskstats`.

For each selected block device

- Read cumulative sectors read/written and I/O time counters.

- Compare with the previous sample.

- Convert sectors to bytes using the kernel's documented sector unit.

- Divide deltas by actual elapsed seconds to get bytes/second.

Avoid double counting

- Do not sum both a physical disk and all its partitions.

- Handle device-mapper, RAID, loop, and virtual devices deliberately.

- Start with a configurable allowlist or device-selection policy.

- Keep device labels stable.

## 4.9 Network throughput calculation

Read `/proc/net/dev`.

For each selected interface

- Read cumulative RX bytes and TX bytes.

- Calculate counter deltas.

- Divide by actual elapsed seconds.

- Convert to Mbps:

```text
mbps = bytes_per_second * 8 / 1_000_000
```

Avoid double counting

- Exclude loopback by default.

- Be deliberate about bridges, veth pairs, bonds, VLANs, and physical interfaces.

- Do not sum interfaces that represent the same traffic at multiple layers.

- Keep interface labels stable and configurable.

## 4.10 Uptime and restart detection

Read `/proc/uptime` and the boot ID when available. A changed boot ID, or a substantial uptime decrease when the ID is unavailable, starts a new baseline. Record a reboot event, clear previous CPU, disk, network and process counters, and wait for a second valid observation before publishing rates.

## 4.11 Stale data handling

Keep the last attempt, last successful core collection, last valid observation per measurement and last probe result separately. Persist the time monitoring was enabled. Before the first success, calculate age from enablement and show **Unknown**. Do not invent a successful timestamp. On re-enable start a new observation period.

For a 60-second schedule, warn at 120 seconds and mark collection critically stale at 300 seconds. For other schedules use two and five expected intervals. Preserve last-known values with their age for diagnosis. Exclude failed, missing or expired values from live totals and threshold evaluation. Mark chart gaps from missed observations even if Prometheus scraped the cache repeatedly.

## 4.12 Server health states

Keep host access, collection quality, service availability and administrative state as separate fields. The inventory shows one primary state using the first matching row and displays all contributing reasons on the detail page.

| State | Condition |
| - | - |
| Disabled | Monitoring is off. Stop scheduled checks and exclude this period from coverage. |
| Maintenance | An approved window is active. Keep the underlying health visible. |
| Unreachable | Configured independent host reachability checks have all failed for three consecutive rounds with no contradictory success. |
| Critical | A fresh required service or resource has a critical condition. |
| Unknown | No usable current evidence exists, including a host awaiting its first collection. |
| Degraded | Only partial evidence remains, a required check is missing, or SSH failed while a service still answers. |
| Warning | A warning threshold has been sustained without a higher-priority condition. |
| Healthy | Required checks have fresh valid results and no condition above applies. |

An SSH authentication error indicates a collection problem. A failing HTTP endpoint indicates a service problem. Neither alone establishes a host outage. A stale-data incident may itself be critical while the host's primary state is unknown.

## 4.13 Required measurements and collection profiles

| Family | Default cadence | Measurements |
| - | - | - |
| CPU and memory | 60 s | Aggregate and per-core times, load, total, used, available, cache, buffers, swap total and used |
| Filesystem | 60 s | Size, used, free, available, read-only state and inode usage by selected mount |
| Block devices | 60 s | Read/write bytes per second, operations per second and mean latency by direction |
| Network | 60 s | Interface state, receive/transmit rates, error and drop deltas by interface |
| Processes | 120 s | Running, sleeping, zombie and total counts, top ten by CPU and resident memory, required process presence |
| Services | 60 s | Selected systemd unit states where supported and independently scheduled endpoint results |
| Identity | Onboarding, reboot and hourly | Hostname, distribution, kernel, architecture, CPU model, core count, RAM, storage and timezone |
| Optional diagnostics | When supported | Linux pressure, swap activity, time offset, TCP states, temperature and hardware health |

Distinguish filesystem free blocks from space available to unprivileged users. Use the same convention for inodes and omit ratios with zero denominators. Divide completed I/O deltas by elapsed seconds for IOPS. Divide accumulated read or write time deltas by matching completions for mean latency. With no completions, show latency as unavailable.

For interval CPU ranking, match process ID and start time across snapshots. Label CPU as a percentage of one logical core, which may exceed 100% for threaded work. Mark first samples as warming up. Limit collection to visible processes and label restricted results. Show PID, short executable name, state, CPU, resident memory, uptime and thread count when available. Keep the latest bounded snapshot in memory. Never collect full arguments or environment variables. Persist only aggregate metrics and configured check results. Process termination and service restarts are outside scope.

---

# 5. Spring Boot Backend Design

## 5.1 Technology baseline

- Java 21

- Spring Boot 3.x, selecting a currently supported compatible release\
  at implementation time

- Gradle

- Spring Web

- Spring Validation

- Spring Data JPA

- Spring JDBC for reporting/complex queries where appropriate

- Spring Actuator

- Micrometer Prometheus registry

- Flyway

- PostgreSQL driver

- SSHJ or another actively maintained SSH library

- JUnit 5 and Testcontainers for integration tests

Verify dependency versions and security advisories before locking the\
production dependency catalog. Do not use floating dependency versions.

## 5.2 Suggested project structure

```text
server-monitoring/
├── monitoring-api/
│   ├── build.gradle
│   └── src/
│       ├── main/
│       │   ├── java/com/company/monitoring/
│       │   │   ├── MonitoringApplication.java
│       │   │   ├── config/
│       │   │   │   ├── AsyncConfig.java
│       │   │   │   ├── SecurityConfig.java
│       │   │   │   ├── SshConfig.java
│       │   │   │   └── MetricsConfig.java
│       │   │   ├── common/
│       │   │   │   ├── api/
│       │   │   │   ├── exception/
│       │   │   │   └── audit/
│       │   │   ├── server/
│       │   │   │   ├── controller/
│       │   │   │   ├── service/
│       │   │   │   ├── repository/
│       │   │   │   ├── model/
│       │   │   │   └── dto/
│       │   │   ├── collector/
│       │   │   │   ├── scheduler/
│       │   │   │   ├── worker/
│       │   │   │   ├── ssh/
│       │   │   │   ├── command/
│       │   │   │   ├── parser/
│       │   │   │   ├── calculation/
│       │   │   │   └── dto/
│       │   │   ├── metrics/
│       │   │   │   ├── registry/
│       │   │   │   ├── cache/
│       │   │   │   └── endpoint/
│       │   │   ├── alert/
│       │   │   ├── incident/
│       │   │   ├── notification/
│       │   │   ├── probe/
│       │   │   └── report/
│       │   └── resources/
│       │       ├── application.yml
│       │       └── db/migration/
│       └── test/
│           └── java/com/company/monitoring/
├── monitoring-frontend/
├── infrastructure/
│   ├── docker-compose.yml
│   ├── nginx/
│   ├── postgres/
│   ├── prometheus/
│   │   ├── prometheus.yml
│   │   └── rules/
│   ├── alertmanager/
│   └── grafana/
│       ├── provisioning/
│       └── dashboards/
├── deployment/
│   ├── scripts/
│   ├── backup/
│   └── systemd/
└── docs/
    ├── architecture.md
    ├── operations-runbook.md
    └── onboarding-remote-server.md
```

## 5.3 Backend module responsibilities

| Module | Responsibility |
| - | - |
| `server` and `template` | Inventory, lifecycle, group assignment, approved check definitions and effective configuration |
| `collector` and `metrics` | Bounded scheduling, SSH, parsing, cache, freshness and gauges |
| `probe` | Independent endpoint checks and results |
| `alert` and `maintenance` | Rule validation, publication, scoped windows and silences |
| `incident` and `notification` | Incident history, assignment, escalation, in-app inbox, delivery queue and Telegram |
| `report` and `realtime` | Bounded historical queries, reports, CSV and live events |
| `common` and `audit` | Authentication, scope checks, audit, validation, responses and errors |

## 5.4 API response contract

Use a consistent response envelope:

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "Request completed",
  "error": null,
  "payload": {}
}
```

For errors:

```json
{
  "success": false,
  "code": "SERVER_NOT_FOUND",
  "message": "The requested server does not exist",
  "error": {
    "details": []
  },
  "payload": null
}
```

## 5.5 Core REST endpoints

### Dashboard

| Method | Endpoint | Purpose |
| - | - | - |
| GET | `/api/v1/dashboard/overview` | Fleet totals and current status |
| GET | `/api/v1/dashboard/health-summary` | Counts for all primary states |

### Servers

| Method | Endpoint | Purpose |
| - | - | - |
| GET | `/api/v1/servers` | Search/filter/paginate server inventory |
| POST | `/api/v1/servers` | Register a server |
| GET | `/api/v1/servers/{id}` | Server details |
| PUT | `/api/v1/servers/{id}` | Update server configuration |
| PATCH | `/api/v1/servers/{id}/status` | Enable/disable monitoring |
| DELETE | `/api/v1/servers/{id}` | Decommission according to retention policy |
| POST | `/api/v1/servers/{id}/test-connection` | Test SSH connectivity and permissions |
| POST | `/api/v1/servers/{id}/collect-now` | Trigger an authorized manual collection |

### Metrics and probes

| Method | Endpoint | Purpose |
| - | - | - |
| GET | `/api/v1/servers/{id}/metrics/latest` | Latest metric snapshot |
| GET | `/api/v1/servers/{id}/storage` | Filesystem inventory/latest usage |
| GET | `/api/v1/servers/{id}/network` | Interface inventory/latest throughput |
| GET | `/api/v1/servers/{id}/collection-history` | Recent collection results |
| GET | `/api/v1/servers/{id}/probes` | Service check results |

### Alerts and incidents

| Method | Endpoint | Purpose |
| - | - | - |
| GET | `/api/v1/alert-rules` | List alert rules |
| POST | `/api/v1/alert-rules` | Create a rule |
| PUT | `/api/v1/alert-rules/{id}` | Update a rule |
| PATCH | `/api/v1/alert-rules/{id}/status` | Enable/disable a rule |
| GET | `/api/v1/incidents` | Search incidents |
| GET | `/api/v1/incidents/{id}` | Incident details/history |
| PATCH | `/api/v1/incidents/{id}/acknowledge` | Acknowledge incident |
| PATCH | `/api/v1/incidents/{id}/resolve` | Resolve incident |

### Operations

| Method | Endpoint | Purpose |
| - | - | - |
| GET | `/api/v1/health/summary` | Application collection health |
| GET | `/api/v1/audit-logs` | Administrative audit history |

Keep `/actuator/prometheus` private and scrape-only. Do not expose it\
through public ingress.

## 5.6 Standard workflows

The following paths use the `/api/v1` prefix. Enforce the same group permissions for bulk queries, single-server calls and streams.

| Method and path | Contract |
| - | - |
| `GET /servers/{id}/processes` | Return the latest authorized snapshot, observation time, visibility and ranking basis. |
| `GET /servers/{id}/effective-config` | Explain inherited checks, revision, overrides, expected cadence and unsupported capabilities. |
| `GET /templates`, `POST /templates`, `PUT /servers/{id}/template` | List, publish an immutable revision and assign a revision with validated overrides. |
| `POST /servers/{id}/probes`, `PUT /servers/{id}/probes/{probeId}` | Create or edit a bounded check, including expected result, timeout and enabled state. |
| `GET /metrics/range` | Accept approved metric keys, server IDs, start, end and step. Return unit, series, timestamps and missing intervals. |
| `GET /events` | Stream authorized changes using Server-Sent Events (SSE). Support snapshot refresh after disconnection. |
| `GET /maintenance-windows`, `POST /maintenance-windows`, `PATCH /maintenance-windows/{id}` | List, schedule or cancel a window with scope, start, end, reason and author. |
| `POST /silences`, `POST /notifications/test` | Temporarily mute selected notifications or test an approved destination. |
| `PATCH /incidents/{id}/assign`, `POST /incidents/{id}/history` | Assign an owner, start investigation or add a note. Return a version for concurrent edits. |
| `GET /notifications`, `GET /incidents/{id}/deliveries` | Show the in-app inbox and delivery outcomes. |
| `GET /reports/{kind}` | Return a filtered report as JSON or CSV with time zone, coverage and exclusions. |

Use UTC instants and half-open ranges `[start, end)`. Bound server count, lookback and returned points. Reject arbitrary queries and unapproved metric keys. Use a request ID for retried mutations and a version check for conflicting edits. A stale version returns HTTP 409. Never retry manual collection by adding duplicate queued work.

---

# 6. SSH Collector Implementation Specification

## 6.1 Collector interfaces

Keep SSH transport, command execution, parsing, and calculations\
separate.

```java
public interface RemoteCommandExecutor {
    CommandResult execute(
        ServerConnection server,
        CollectionCommand command
    );
}
```

```java
public record CommandResult(
    String stdout,
    String stderr,
    Integer exitCode,
    long durationMillis
) {}
```

```java
public interface MetricParser {
    ParsedHostMetrics parse(CollectionCommandOutput output);
}
```

```java
public interface MetricsCalculator {
    CalculatedHostMetrics calculate(
        ParsedHostMetrics current,
        ParsedHostMetrics previous,
        Duration elapsed
    );
}
```

A command definition must be selected from a fixed enum or allowlist.\
Never accept arbitrary shell commands from the API or database.

## 6.2 SSH session lifecycle

The SSH client must meet these requirements.

- Load a managed `known_hosts` file.

- Reject unknown or changed host keys.

- Use configured connect and command deadlines.

- Authenticate with a key from a secret mount/secret manager.

- Close command channels, sessions, and clients in `finally`/try-with-resources style.

- Capture stdout, stderr, and exit status.

- Bound output size.

- Enforce a total task deadline, not merely a socket read timeout.

- Stop work when the task deadline expires.

**Implementation warning:** A blocking stream read such as\
`transferTo()` can block before a later `join(timeout)` is reached. A\
timeout applied after a blocking read does not protect that read.\
Execute command reading under a bounded deadline using a carefully\
tested asynchronous/channel-read strategy, and cancel/close the SSH\
channel when the deadline expires.

## 6.3 Suggested command allowlist

The exact command set should be validated against the supported Linux\
distributions.

| Operation | Data source / command |
| - | - |
| CPU | Read `/proc/stat` |
| Load | Read `/proc/loadavg` |
| Memory | Read `/proc/meminfo` |
| Uptime | Read `/proc/uptime` |
| Network | Read `/proc/net/dev` |
| Disk I/O | Read `/proc/diskstats` |
| Filesystems | `findmnt --json` or a tested `df` strategy |
| Processes | Fixed `ps` fields or approved `/proc` reads |
| System identity | Fixed `uname` and selected OS release fields |
| Boot identity | Read `/proc/sys/kernel/random/boot_id` if available |
| Local services | Fixed read-only unit-state operation |

Prefer a forced-command wrapper that exposes logical operations such as\
`collect-cpu`, `collect-memory`, and `collect-storage`, rather than\
granting unrestricted shell access. The wrapper must validate arguments\
and return predictable machine-readable output.

## 6.4 Scheduling and concurrency

Use a dedicated scheduler and worker service. Do not call an `@Async`\
method from another method in the same Spring bean and expect Spring\
proxying to apply. A self-invocation bypasses the proxy.

Distribute host start times across the interval. Admit at most one pending or running collection per host, including manual requests. Recheck enablement after acquiring the lock. Run all due read-only operations in a single authenticated session with separate results and bounded output. Release the lock in a finalizer.

Expire superseded tasks and count skipped intervals. Back off repeated transport failures with jitter and a configurable cap, then reset on success. Continue independent probes and freshness timers. Use separate bounded pools so a slow SSH session cannot starve service checks.

Start with 5 core workers, 10 maximum workers and a queue capacity of 100 for 5–50 servers. Allow one active collection per host. Set an SSH connect timeout of 5 seconds, a command timeout of 10 seconds and an overall task deadline of 30 seconds.

Benchmark and tune these values using real server response times. Do not\
create an unbounded thread pool or queue.

For multiple Spring Boot replicas, an in-memory lock is insufficient.\
Use a distributed scheduler/lease mechanism (for example, a database\
lease table or a dedicated distributed scheduler) so two replicas do not\
collect the same server simultaneously.

## 6.5 Counter baseline storage

Counter-based metrics require previous values. Store baselines keyed by

- server ID

- metric family

- device/interface identifier

- boot identity or uptime generation

Use a monotonic clock for elapsed duration inside one collector process\
where possible. Persisting raw baselines across process restarts is\
optional; it is safer to discard the baseline after restart and wait for\
the next sample.

If the server rebooted, the device changed, or a counter decreased,\
reset that baseline and omit the rate for that interval.

## 6.6 Partial collection policy

| Outcome | Persistence and freshness |
| - | - |
| Complete | Set `success=true` and `partial_success=false`. Advance the core timestamp and all valid observations. |
| Partial | Set `success=false` and `partial_success=true`. Save failed families and advance only valid observations. Advance the core timestamp only if all required core families succeeded. |
| Failed | Set both flags false. Preserve prior timestamps, record the error category and invalidate affected live readings. |

The Linux template requires CPU, memory, selected mounts, disk, network and uptime as core families. A missing scheduled process snapshot is partial. A disabled or unsupported optional check is recorded as such and skipped. A required but unsupported check must be addressed during onboarding. A first counter baseline is a successful read with an unavailable rate.

---

# 7. PostgreSQL Database Design

Use PostgreSQL for configuration and operational records. Use Flyway\
migrations. Set JPA schema generation to `validate`, not `update`.

## 7.1 Entity relationship overview

```mermaid
erDiagram
    SERVER_GROUPS ||--o{ SERVERS : contains
    SERVERS ||--o{ COLLECTION_HISTORY : produces
    SERVERS ||--o{ SERVER_PROBES : has
    ALERT_RULES ||--o{ INCIDENTS : triggers
    SERVERS ||--o{ INCIDENTS : experiences
    INCIDENTS ||--o{ INCIDENT_HISTORY : records
    USERS ||--o{ INCIDENT_HISTORY : performs
    USERS ||--o{ AUDIT_LOGS : creates
```

## 7.2 Core schema

The following is a starting migration. Review naming, retention,\
user/identity integration, and ownership before production rollout.

```sql
CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE server_groups (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_code VARCHAR(80) NOT NULL UNIQUE,
    group_name VARCHAR(150) NOT NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE servers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID REFERENCES server_groups(id),
    server_code VARCHAR(80) NOT NULL UNIQUE,
    server_name VARCHAR(150) NOT NULL,
    hostname VARCHAR(255),
    vpn_ip INET NOT NULL,
    ssh_port INTEGER NOT NULL DEFAULT 22,
    environment VARCHAR(40) NOT NULL,
    operating_system VARCHAR(100),
    location VARCHAR(150),
    ssh_username VARCHAR(100) NOT NULL,
    credential_reference VARCHAR(255) NOT NULL,
    collection_interval_seconds INTEGER NOT NULL DEFAULT 60,
    connect_timeout_ms INTEGER NOT NULL DEFAULT 5000,
    command_timeout_ms INTEGER NOT NULL DEFAULT 10000,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(30) NOT NULL DEFAULT 'UNKNOWN',
    last_seen_at TIMESTAMPTZ,
    last_collection_at TIMESTAMPTZ,
    last_success_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_servers_ssh_port CHECK (ssh_port BETWEEN 1 AND 65535),
    CONSTRAINT ck_servers_collection_interval CHECK (collection_interval_seconds >= 30),
    CONSTRAINT ck_servers_status CHECK (
        status IN ('UNKNOWN', 'HEALTHY', 'WARNING', 'CRITICAL', 'UNREACHABLE', 'DISABLED')
    )
);

CREATE INDEX idx_servers_group_id ON servers(group_id);
CREATE INDEX idx_servers_enabled_status ON servers(enabled, status);
CREATE INDEX idx_servers_vpn_ip ON servers(vpn_ip);

CREATE TABLE collection_history (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    server_id UUID NOT NULL REFERENCES servers(id) ON DELETE CASCADE,
    collection_started_at TIMESTAMPTZ NOT NULL,
    collected_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    success BOOLEAN NOT NULL,
    partial_success BOOLEAN NOT NULL DEFAULT FALSE,
    duration_ms INTEGER,
    error_code VARCHAR(80),
    error_message TEXT,
    failed_metric_families JSONB,
    CONSTRAINT ck_collection_duration CHECK (duration_ms IS NULL OR duration_ms >= 0)
);

CREATE INDEX idx_collection_server_time
    ON collection_history(server_id, collected_at DESC);

CREATE INDEX idx_collection_failures
    ON collection_history(collected_at DESC)
    WHERE success = FALSE;

CREATE TABLE alert_rules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    rule_code VARCHAR(100) NOT NULL UNIQUE,
    rule_name VARCHAR(150) NOT NULL,
    metric_name VARCHAR(150) NOT NULL,
    operator VARCHAR(20) NOT NULL,
    threshold NUMERIC(20, 6) NOT NULL,
    duration_seconds INTEGER NOT NULL DEFAULT 300,
    severity VARCHAR(20) NOT NULL,
    scope JSONB,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_alert_operator CHECK (
        operator IN ('GT', 'GTE', 'LT', 'LTE', 'EQ', 'NE')
    ),
    CONSTRAINT ck_alert_severity CHECK (
        severity IN ('INFO', 'WARNING', 'CRITICAL')
    ),
    CONSTRAINT ck_alert_duration CHECK (duration_seconds >= 0)
);

CREATE TABLE incidents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    server_id UUID REFERENCES servers(id) ON DELETE SET NULL,
    alert_rule_id UUID REFERENCES alert_rules(id) ON DELETE SET NULL,
    fingerprint VARCHAR(255) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    severity VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    acknowledged_at TIMESTAMPTZ,
    acknowledged_by VARCHAR(150),
    resolved_at TIMESTAMPTZ,
    resolved_by VARCHAR(150),
    last_notified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_incident_severity CHECK (
        severity IN ('INFO', 'WARNING', 'CRITICAL')
    ),
    CONSTRAINT ck_incident_status CHECK (
        status IN ('OPEN', 'ACKNOWLEDGED', 'INVESTIGATING', 'RESOLVED')
    )
);

CREATE UNIQUE INDEX uq_active_incident_fingerprint
    ON incidents(fingerprint)
    WHERE status IN ('OPEN', 'ACKNOWLEDGED', 'INVESTIGATING');

CREATE INDEX idx_incidents_status_started
    ON incidents(status, started_at DESC);

CREATE INDEX idx_incidents_server_started
    ON incidents(server_id, started_at DESC);

CREATE TABLE incident_history (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    incident_id UUID NOT NULL REFERENCES incidents(id) ON DELETE CASCADE,
    action VARCHAR(50) NOT NULL,
    old_status VARCHAR(30),
    new_status VARCHAR(30),
    note TEXT,
    actor VARCHAR(150),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_incident_history_incident_time
    ON incident_history(incident_id, created_at DESC);

CREATE TABLE server_probes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    server_id UUID NOT NULL REFERENCES servers(id) ON DELETE CASCADE,
    probe_code VARCHAR(100) NOT NULL,
    probe_type VARCHAR(20) NOT NULL,
    target VARCHAR(500) NOT NULL,
    interval_seconds INTEGER NOT NULL DEFAULT 60,
    timeout_ms INTEGER NOT NULL DEFAULT 5000,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_server_probe UNIQUE(server_id, probe_code),
    CONSTRAINT ck_probe_type CHECK (probe_type IN ('HTTP', 'TCP'))
);

CREATE TABLE audit_logs (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor VARCHAR(150) NOT NULL,
    action VARCHAR(100) NOT NULL,
    resource_type VARCHAR(100) NOT NULL,
    resource_id VARCHAR(150),
    source_ip INET,
    details JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_logs_time ON audit_logs(created_at DESC);
CREATE INDEX idx_audit_logs_resource ON audit_logs(resource_type, resource_id);
```

## 7.3 Schema notes

- `credential_reference` points to a secret manager or mounted secret;\
  it is not the private key.

- `collection_history` stores collection events, not every metric\
  sample.

- `failed_metric_families` records partial collection details.

- `incidents.fingerprint` prevents duplicate active incidents.

- Use transactions when changing incident status and inserting\
  incident history.

- Add a users/roles schema only if the platform does not integrate\
  with an existing identity provider.

- Consider partitioning or scheduled retention for\
  `collection_history` and `audit_logs` as volume grows.

- Do not store Prometheus time-series samples in PostgreSQL.

- Use Flyway migrations for all schema changes.

## 7.4 Standard release migrations

Use a new Flyway migration after the baseline above. The schema excerpt below covers the configuration and lifecycle changes. Keep existing applied migrations immutable.

```sql
ALTER TABLE servers DROP CONSTRAINT ck_servers_status;
ALTER TABLE servers ADD CONSTRAINT ck_servers_status CHECK (
    status IN ('UNKNOWN','HEALTHY','WARNING','CRITICAL','UNREACHABLE',
               'DEGRADED','DISABLED')
);
ALTER TABLE servers
    ADD COLUMN monitoring_enabled_at TIMESTAMPTZ,
    ADD COLUMN owner_team TEXT,
    ADD COLUMN tags JSONB NOT NULL DEFAULT '{}',
    ADD COLUMN inventory JSONB NOT NULL DEFAULT '{}',
    ADD COLUMN check_overrides JSONB NOT NULL DEFAULT '{}';
UPDATE servers SET monitoring_enabled_at = COALESCE(last_success_at, created_at)
WHERE enabled;

CREATE TABLE monitoring_templates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code TEXT NOT NULL,
    revision INTEGER NOT NULL CHECK (revision > 0),
    parent_id UUID REFERENCES monitoring_templates(id),
    checks JSONB NOT NULL,
    UNIQUE (code, revision)
);
ALTER TABLE servers ADD COLUMN template_id UUID REFERENCES monitoring_templates(id);

ALTER TABLE server_probes DROP CONSTRAINT ck_probe_type;
ALTER TABLE server_probes ADD CONSTRAINT ck_probe_type
    CHECK (probe_type IN ('HTTP','HTTPS','TCP','DNS','TLS','ICMP'));
ALTER TABLE server_probes ADD COLUMN expectations JSONB NOT NULL DEFAULT '{}';

CREATE TABLE maintenance_windows (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    server_id UUID REFERENCES servers(id),
    group_id UUID REFERENCES server_groups(id),
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    reason TEXT NOT NULL,
    created_by TEXT NOT NULL,
    cancelled_at TIMESTAMPTZ,
    CHECK (num_nonnulls(server_id, group_id) = 1),
    CHECK (ends_at > starts_at)
);
CREATE INDEX ix_maintenance_time ON maintenance_windows(starts_at, ends_at);

ALTER TABLE incidents
    ADD COLUMN assigned_to TEXT,
    ADD COLUMN root_cause TEXT,
    ADD COLUMN resolution_note TEXT,
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

CREATE TABLE notification_outbox (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    incident_id UUID NOT NULL REFERENCES incidents(id),
    event_key TEXT NOT NULL UNIQUE,
    channel TEXT NOT NULL,
    state TEXT NOT NULL DEFAULT 'PENDING',
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    delivered_at TIMESTAMPTZ,
    last_error_code TEXT
);
CREATE INDEX ix_outbox_due ON notification_outbox(next_attempt_at)
    WHERE state = 'PENDING';
```

Derive maintenance at query time to preserve underlying server health. Retain historical group membership or record which servers each window covered. Use separate follow-up migrations for scoped silences, rule deployment revisions, delivery attempts, and check state transitions. Store each transition with source, event ID, server or probe ID, state and UTC time. Use those events to reconstruct availability across restarts. Keep samples in Prometheus. Decommission with a soft delete while dependent history is retained.

---

# 8. Prometheus Integration

## 8.1 Data path

1. Spring Boot maintains the latest successfully collected values.

2. Micrometer gauges expose those values.

3. Prometheus scrapes `/actuator/prometheus`.

4. Prometheus stores samples in its TSDB.

5. Grafana queries Prometheus.

6. Prometheus evaluates alert rules.

7. Alertmanager routes alerts to the Spring Boot webhook or another\
   configured receiver.

8. Spring Boot deduplicates incidents and sends Telegram notifications.

## 8.2 Application configuration

Example `application.yml`:

```yaml
server:
  port: 8080
  shutdown: graceful

spring:
  application:
    name: monitoring-api
  datasource:
    url: ${DB_URL:jdbc:postgresql://postgres:5432/monitoring_db}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
  flyway:
    enabled: true

monitoring:
  collection:
    interval-ms: 60000
    initial-delay-ms: 10000
    max-concurrent: 10
    queue-capacity: 100
    overall-deadline-ms: 30000
  ssh:
    known-hosts: ${SSH_KNOWN_HOSTS:/etc/monitoring/ssh/known_hosts}
    connect-timeout-ms: 5000
    command-timeout-ms: 10000
    private-key-path: ${SSH_PRIVATE_KEY_PATH:/run/secrets/monitoring_ssh_key}

management:
  endpoints:
    web:
      exposure:
        include: health,prometheus
  endpoint:
    health:
      probes:
        enabled: true
  prometheus:
    metrics:
      export:
        enabled: true
```

Do not commit real credentials or private key contents into this file.

## 8.3 Prometheus configuration

`infrastructure/prometheus/prometheus.yml`:

```yaml
global:
  scrape_interval: 15s
  evaluation_interval: 15s
  scrape_timeout: 10s

scrape_configs:
  - job_name: monitoring-api
    metrics_path: /actuator/prometheus
    static_configs:
      - targets:
          - monitoring-api:8080

rule_files:
  - /etc/prometheus/rules/*.yml

alerting:
  alertmanagers:
    - static_configs:
        - targets:
            - alertmanager:9093
```

## 8.4 Metric naming

Use stable metric names and low-cardinality labels.

| Measurement | Example exported series |
| - | - |
| CPU, load and uptime | `monitored_server_cpu_usage_ratio`, `monitored_server_cpu_core_usage_ratio`, `monitored_server_load1`, `monitored_server_load5`, `monitored_server_load15`, `monitored_server_uptime_seconds` |
| Memory | `monitored_server_memory_usage_ratio`, `monitored_server_memory_total_bytes`, `monitored_server_memory_available_bytes`, `monitored_server_swap_used_bytes` |
| Filesystems | `monitored_server_filesystem_usage_ratio`, `monitored_server_filesystem_size_bytes`, `monitored_server_filesystem_available_bytes`, `monitored_server_filesystem_inode_usage_ratio` |
| Disk | `monitored_server_disk_read_bytes_per_second`, `monitored_server_disk_write_bytes_per_second`, `monitored_server_disk_read_iops`, `monitored_server_disk_read_latency_seconds` |
| Network | `monitored_server_network_receive_bytes_per_second`, `monitored_server_network_transmit_bytes_per_second`, `monitored_server_network_receive_errors_total` |
| Processes and probes | `monitored_server_process_count`, `monitored_probe_success`, `monitored_probe_duration_seconds`, `monitored_probe_last_observation_timestamp_seconds`, `monitored_probe_consecutive_failures` |
| Collection health | `monitored_server_last_success_timestamp_seconds`, `monitored_server_collection_success`, `monitored_server_collection_duration_seconds`, `monitored_server_collection_failures_total`, `monitored_server_family_valid` |

Use `server_id`, `server_code`, `server_group` and `environment` consistently. Add `device`, `interface`, `mountpoint`, `core`, `family` or bounded `probe_id` only to relevant series. Keep one aggregate CPU series per server. Never use PID, process arguments, raw URLs, incident IDs or arbitrary tags as labels.

Avoid labels containing

- timestamps

- error messages

- request IDs

- arbitrary command output

- unbounded process names

- user-generated descriptions

Register gauges once and update their backing values. Do not register a\
new gauge on every collection. Remove meters when a server/device is\
permanently decommissioned. If multiple application replicas are\
deployed, make sure every scrape target exposes a coherent fleet view or\
use a dedicated shared metrics aggregation strategy.

## 8.5 Alert rules

The following values are starting points for a 60-second monitoring profile. Tune them by environment, role, network path and workload. A condition must persist for the stated time using fresh data. A single failed observation can change the detail view before a notification is due.

| Signal | Warning | Critical | Evaluation |
| - | - | - | - |
| CPU utilization | ≥80% | ≥95% | 5 min |
| Memory utilization | ≥80% | ≥90% | 5 min |
| Filesystem space or inodes | ≥80% | ≥90% | 5 min per mount |
| CPU iowait | ≥15% | ≥30% | 5 min |
| Packet loss when measurable | ≥5% | ≥15% | 3 min with a defined sample count |
| Network round trip | ≥100 ms | ≥300 ms | 3 min |
| HTTP response time | ≥1 s | ≥3 s | 5 min |
| TLS certificate remaining lifetime | ≤30 days | ≤7 days | On observation |
| Host reachability or service availability | 2 failed rounds | 3 failed rounds | Count completed checks, never scrapes |
| Age of core collection | ≥2 intervals | ≥5 intervals | From last core success or enablement |

For each enabled host expose `monitored_server_collection_reference_timestamp_seconds`, initialized from enablement until a core success, and `monitored_server_collection_interval_seconds`. Emit a validity gauge with a bounded `family` label, updated after each attempt. For a missing mount omit its current value independently of other mounts. Compute age at rule evaluation time so a stalled scheduler cannot keep a gauge fresh.

Example subset for `infrastructure/prometheus/rules/server-alerts.yml`

```yaml
groups:
  - name: server-health
    rules:
      - record: server:collection_age_intervals
        expr: |
          (time() - monitored_server_collection_reference_timestamp_seconds)
            / on(server_id) monitored_server_collection_interval_seconds
      - alert: ServerCollectionStale
        expr: server:collection_age_intervals >= 2
        labels:
          severity: warning
        annotations:
          summary: "Core collection is at least two intervals old"
      - alert: ServerCollectionStaleCritical
        expr: server:collection_age_intervals >= 5
        labels:
          severity: critical
        annotations:
          summary: "Core collection is at least five intervals old"
      - alert: ServerCpuHigh
        expr: |
          (monitored_server_cpu_usage_ratio >= 0.80)
            and on(server_id) (server:collection_age_intervals < 2)
            and on(server_id) (monitored_server_family_valid{family="cpu"} == 1)
        for: 5m
        labels:
          severity: warning
        annotations:
          summary: "CPU has remained at or above 80% for five minutes"
      - alert: ServerCpuCritical
        expr: |
          (monitored_server_cpu_usage_ratio >= 0.95)
            and on(server_id) (server:collection_age_intervals < 2)
            and on(server_id) (monitored_server_family_valid{family="cpu"} == 1)
        for: 5m
        labels:
          severity: critical
        annotations:
          summary: "CPU has remained at or above 95% for five minutes"
      - alert: MonitoringApiScrapeFailed
        expr: up{job="monitoring-api"} == 0
        for: 1m
        labels:
          severity: critical
        annotations:
          summary: "Prometheus cannot scrape the monitoring API"
```

Apply equivalent freshness, per-resource validity and duration guards to memory, filesystem, inode and other rules. Monitor SSH collection failures separately from reachability. Use probe timestamps for service checks. A missing scrape target needs a platform alert and an external watchdog. Never infer a fleet outage from one missing metrics endpoint.

## 8.6 Alert ownership and publication

Prometheus is the sole threshold evaluator. Spring Boot stores approved definitions in PostgreSQL. Generate rule files from typed templates, validate syntax and fixture outcomes, stage the change, then have the deployment process reload Prometheus. Record the active revision and show pending or failed publication in the portal. Keep the last working rules on failure.

Map warning and critical variants to a common condition key. Keep only the highest active severity for each affected resource and use a configurable healthy recovery interval to limit flapping. Alertmanager groups related alerts and sends firing and resolved events to the internal Spring Boot webhook. Spring Boot owns incident history and delivery. Configure an authenticated internal receiver and reject duplicate or out-of-order events.

---

# 9. Incident and Notification Flow

```mermaid
flowchart TD
    A["Validated webhook"] --> B{"Event current?"}
    B -->|No| C["Ignore duplicate or older event"]
    B -->|Yes| D{"Any severity active?"}
    D -->|Yes| E["Open or update one incident"]
    D -->|No| F{"Recovery confirmed?"}
    F -->|No| G["Keep open and flag missing evidence"]
    F -->|Yes| H["Resolve active incident"]
    E --> I["Record history and delivery decision"]
    H --> I
    I --> J{"Notifications allowed?"}
    J -->|Yes| K["Queue notification"]
    J -->|No| L["Record suppression reason"]
```

## 9.1 Fingerprint

Build a stable key from server ID, condition key and resource identity (mount, interface, device or probe ID). Use a platform identity for central failures. Exclude changing values, severity and time. Keep the individual alert instances so clearing the warning cannot resolve an active critical incident. Apply the active-incident unique index and retry a concurrent insert as an update.

## 9.2 Incident lifecycle

- `OPEN`: New active incident.

- `ACKNOWLEDGED`: An operator has accepted ownership.

- `INVESTIGATING`: Work is in progress.

- `RESOLVED`: Alert condition has cleared or an authorized operator\
  has resolved it.

Every transition should write an `incident_history` record with actor,\
timestamp, previous status, new status, and optional note.

## 9.3 Telegram notification

Include

- Severity

- Server name/code

- Environment

- Alert title

- Observed value and threshold

- Mount point/device/interface if relevant

- First-seen time

- Link to internal incident/dashboard

Add notification deduplication and rate limiting. Avoid sending a\
Telegram message every 15-second Prometheus evaluation. Notify on\
incident creation, escalation, and resolution, with optional controlled\
reminders.

## 9.4 Ownership, escalation and delivery

Record affected resource, observed value, threshold, first detection, owner, acknowledgement, timeline, resolution time, cause and notes. An operator can acknowledge, assign or investigate. Recovery can close any active state. A resolved alert caused by expired data requires fresh recovery evidence before sending an all-clear. Record a reason for manual resolution and surface a still-firing condition again.

Update incident, history and notification outbox in one transaction. Deduplicate by incident ID, transition sequence, channel and destination. Workers retry transient failures with a limit, record attempt times and results, and surface exhausted attempts in platform health. A delivery timeout may leave the external result unknown. Reconcile before retrying where possible.

Show incidents in the in-app inbox immediately. Send Telegram on opening, severity escalation and confirmed recovery. If a critical incident is unacknowledged after the configured delay, notify the next responsible contact once per escalation step. Acknowledgement stops reminders while preserving the incident and recovery notice.

## 9.5 Maintenance and silences

A maintenance window covers a server or group for `[start, end)`. Require an owner, reason, scope and end time. Show local time and zone in the portal, persist UTC and audit creation, edits and cancellation. Continue checking hosts, calculating underlying health and recording transitions. Suppress affected deliveries at dispatch time, including retries. Keep the Alertmanager webhook flowing.

A silence only mutes matching notifications. It never changes downtime accounting. Merge overlapping maintenance intervals and re-evaluate current incidents when the last window ends. Send one notification for each continuing problem, skip already recovered problems and avoid recovery messages for incidents never announced. Suppress no unrelated server or platform alerts.

---

# 10. Application and Service Availability Checks

Define required services for each server role. Run endpoint probes centrally through a bounded Spring Boot worker pool. The optional central Blackbox Exporter can replace equivalent endpoint checks later. Assign each probe to one executor. No remote exporter is required.

| Check | Success criteria | Record |
| - | - | - |
| HTTP or HTTPS | Expected status and optional bounded content match. Validate TLS for HTTPS. | Duration, status, match result and error class |
| TCP | An approved listener accepts a connection within its deadline. | Connection time and result |
| DNS | Approved resolver returns the expected record or permitted answer set. | Query duration and result |
| TLS | Certificate chain, hostname and validity match the configured endpoint. | Expiry, remaining lifetime and verification result |
| ICMP when permitted | Replies arrive within the configured round. | Sent and received counts, loss and round-trip time |
| Systemd | Approved local unit has the expected state. | Unit state and observation time through SSH |
| Required process | Approved executable is present in a complete visible snapshot. | Matched count and snapshot coverage |

Use a 60-second default probe interval and a 5-second deadline shorter than the interval. Classify results as `UP`, `DOWN` or `UNKNOWN`. An unsupported check, missed run, incomplete process list or broken probe worker produces unknown evidence. Keep consecutive failure counts per check. Use a designated independent reachability check for host status and report blocked ICMP as unavailable where the network disallows it.

At onboarding validate permitted destinations, ports, URL schemes and resolved addresses against the approved VPN inventory. Recheck the actual connection address and disable redirects by default. Limit response size and time, use safe read-only endpoints and discard response bodies. Never expose arbitrary shell input or unrestricted probe targets. Record probe ID, source, timestamp, duration and a bounded outcome code.

**Example.** A successful connection to the database port shows that the listener answers. A slow application can still be in warning. When the SSH key fails but the application answers, show degraded collection and retain the independent availability result.

---

# 11. Angular Frontend Specification

## 11.1 Main navigation

| Area | Pages |
| - | - |
| Dashboard | Fleet overview and fullscreen operations view |
| Infrastructure | Servers, inventory, groups and templates |
| Monitoring | Resources, processes, services, interfaces and endpoint checks |
| Operations | Incidents, timeline, rules, silences, maintenance and delivery history |
| Analytics | Historical comparison, availability, usage and incident reports |
| Administration | Users, roles, credentials, audit, settings and platform health |

## 11.2 Dashboard overview

Show counts for every primary state in section 4.12. They must sum to the filtered inventory. Keep incident count separate. Provide a health map with text labels, affected-server links, environment and group filters, top CPU and memory consumers, fullest mounts, network traffic and recent failures. A tile opens the matching filtered list. Preserve filters and time range on return.

Display freshness and the number of included hosts beside each aggregate. Use an unweighted average of fresh per-host CPU ratios, memory used divided by total memory across the same eligible hosts, highest selected mount utilization and summed throughput of non-overlapping interfaces. Show unavailable when the denominator is zero.

Use one authenticated SSE stream per session for state changes. Load a snapshot first, coalesce bursts, re-fetch authorized state on reconnect and fall back to bounded polling. Display the last observed measurement and connection state separately. A heartbeat only confirms stream connectivity.

## 11.3 Server inventory

Search by name, code, environment, group, owner, location and tags. Paginate and sort on the server. Include permitted VPN address, status, SSH result, last success, sample age, CPU, RAM and fullest mount. Support registration, connection testing, enabling, disabling and audited decommissioning.

### Monitoring templates

| Template | Checks added |
| - | - |
| Linux Standard | Core resources, boot ID, uptime, identity, process snapshot and collection quality |
| Web Server | Linux Standard plus web unit state, HTTPS, DNS and certificate expiry |
| Application Server | Linux Standard plus required process, health endpoint and latency |
| Database Server | Linux Standard plus configured unit and TCP listener |
| Storage Server | Linux Standard plus selected mounts, inodes, device latency and read-only state |
| Critical Production | A chosen base profile with tighter service intervals and escalation settings |

Assign one versioned template per server. Resolve global defaults, parent templates, selected revision and explicit server overrides in that order. Reject cycles, unknown checks, duplicate identities and invalid durations. Show the effective configuration and unsupported checks before activation. A new template revision requires an explicit rollout with a preview, audit entry and rollback option.

**Onboarding example.** Register a web server, verify its SSH host key, test access, then select Web Server. Confirm the expected HTTPS response and authorized DNS resolver. Preview inherited CPU limits and a server-specific mount override. Enable collection, verify a first snapshot and wait for a second sample before interpreting rates.

## 11.4 Server detail page

Provide Overview, CPU, Memory, Storage, Network, Processes, Services, Collection History, Incidents and Configuration tabs. Include OS, kernel, architecture, capacity, last reboot, uptime, timezone and owner. Link an incident to its affected resource and original time window.

Offer 15 minutes, 30 minutes, 1, 6, 12 and 24 hours, 7 and 30 days, and custom ranges within retention. Include refresh, zoom, tooltips with units, minimum, maximum, average, applicable percentiles, thresholds, incident markers, CSV and fullscreen. Compare the same metric on multiple hosts or against a previous period. Label downsampling and preserve gaps. Use bounded backend queries or authorized Grafana links. Keep Prometheus private.

## 11.5 UX states

Every metric widget must support

- Loading

- No data

- Fresh data

- Stale data

- Collection failed

- Partial data

- Server disabled

Do not show `0` for missing metrics. Use an explicit unavailable/stale\
state.

## 11.6 Reports and time accounting

Support on-demand reports for a selected time range, server, environment or group. Include the time zone, generation time, applied filters and observation coverage in the CSV and portal. Restrict exports to permitted fields and neutralize spreadsheet formulas in user-entered text. Scheduled email, PDF and Excel workbooks are later options.

| Report | Measures |
| - | - |
| Infrastructure health | State counts, open incidents, collection success and latest failures |
| Availability and downtime | Observed up and down time, unknown duration, maintenance exclusions, outage count and coverage |
| Resource use | Average and peak CPU, memory, disk and network usage with highest consumers |
| Incident response | Opened, resolved and outstanding cases, acknowledgement time, resolution time and repeat offenders |

Calculate availability per explicitly selected probe or host reachability policy. Split intervals at state changes, freshness expiry, disablement and maintenance boundaries. Clip to the requested period and subtract the union of planned maintenance once. Exclude disabled periods. Unknown time includes unavailable history, gaps and unobserved time before the first sample.

```text
eligible = up + down + unknown
observed_availability_percent = 100 * up / (up + down)
coverage_percent = 100 * (up + down) / eligible
```

Show **N/A** for a zero denominator. For example, a 60-minute window containing 10 minutes of maintenance, 42 up, 3 down and 5 unknown yields 93.33% observed availability and 90% coverage. Show both figures together. This operational measure does not establish contractual SLA compliance.

Measure acknowledgement and resolution from incident opening. Report means, included case counts and outstanding cases separately. Calculate detection delay only when an independent event start time exists. Aggregate distinct observations to avoid overweighting repeated scrapes.

---

# 12. Grafana Dashboard Specification

Create provisioned dashboards for:

1. Fleet overview

2. Per-server overview

3. CPU and load

4. Memory

5. Filesystem usage

6. Network throughput

7. Disk I/O

8. Collection health

9. Service latency, certificate lifetime and probe coverage

10. Collector saturation and delivery backlog

Use the `server_id`, `environment` and `server_group` variables.

Provide a clear link from an Angular server detail page to the\
corresponding Grafana dashboard, preserving the selected server\
variable.

---

# 13. Docker Compose Deployment

## 13.1 Deployment principles

- Pin every image to a tested version or immutable digest.

- Use persistent volumes for PostgreSQL, Prometheus, Alertmanager and Grafana.

- Keep internal services on private Docker networks.

- Publish only Nginx HTTPS.

- Mount SSH private key and known-hosts file read-only.

- Run containers as non-root where supported.

- Add health checks and restart policies.

- Set resource limits based on load tests.

- Keep secrets outside the Compose file.

- Back up PostgreSQL and Prometheus data according to separate\
  retention requirements.

## 13.2 Compose baseline

This is a deployment template. Replace image versions, domains, secrets,\
health checks, and resource settings with values tested in your\
environment.

```yaml
services:
  nginx:
    image: nginx:1.27-alpine
    container_name: monitoring-nginx
    ports:
      - "443:443"
    volumes:
      - ./nginx/conf.d:/etc/nginx/conf.d:ro
      - ./nginx/certs:/etc/nginx/certs:ro
    depends_on:
      - monitoring-frontend
      - monitoring-api
    restart: unless-stopped
    networks:
      - frontend
      - backend

  monitoring-frontend:
    image: registry.example.internal/monitoring-frontend:1.0.0
    container_name: monitoring-frontend
    restart: unless-stopped
    networks:
      - frontend

  monitoring-api:
    image: registry.example.internal/monitoring-api:1.0.0
    container_name: monitoring-api
    environment:
      DB_URL: jdbc:postgresql://postgres:5432/monitoring_db
      DB_USERNAME: ${DB_USERNAME}
      DB_PASSWORD: ${DB_PASSWORD}
      SSH_PRIVATE_KEY_PATH: /run/secrets/monitoring_ssh_key
      SSH_KNOWN_HOSTS: /etc/monitoring/ssh/known_hosts
      TELEGRAM_BOT_TOKEN: ${TELEGRAM_BOT_TOKEN}
      TELEGRAM_CHAT_ID: ${TELEGRAM_CHAT_ID}
    volumes:
      - ./ssh/known_hosts:/etc/monitoring/ssh/known_hosts:ro
      - ./ssh/monitoring_ed25519:/run/secrets/monitoring_ssh_key:ro
    depends_on:
      postgres:
        condition: service_healthy
    restart: unless-stopped
    networks:
      - backend
      - monitoring-vpn

  postgres:
    image: postgres:16
    container_name: monitoring-postgres
    environment:
      POSTGRES_DB: monitoring_db
      POSTGRES_USER: ${DB_USERNAME}
      POSTGRES_PASSWORD: ${DB_PASSWORD}
    volumes:
      - postgres_data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${DB_USERNAME} -d monitoring_db"]
      interval: 10s
      timeout: 5s
      retries: 5
    restart: unless-stopped
    networks:
      - backend

  prometheus:
    image: prom/prometheus:v2.55.1
    container_name: monitoring-prometheus
    command:
      - "--config.file=/etc/prometheus/prometheus.yml"
      - "--storage.tsdb.path=/prometheus"
      - "--storage.tsdb.retention.time=30d"
    volumes:
      - ./prometheus/prometheus.yml:/etc/prometheus/prometheus.yml:ro
      - ./prometheus/rules:/etc/prometheus/rules:ro
      - prometheus_data:/prometheus
    restart: unless-stopped
    networks:
      - backend

  alertmanager:
    image: prom/alertmanager:v0.27.0
    container_name: monitoring-alertmanager
    volumes:
      - ./alertmanager/alertmanager.yml:/etc/alertmanager/alertmanager.yml:ro
      - alertmanager_data:/alertmanager
    command:
      - "--config.file=/etc/alertmanager/alertmanager.yml"
      - "--storage.path=/alertmanager"
    restart: unless-stopped
    networks:
      - backend

  grafana:
    image: grafana/grafana:11.3.0
    container_name: monitoring-grafana
    environment:
      GF_SECURITY_ADMIN_USER: ${GRAFANA_ADMIN_USER}
      GF_SECURITY_ADMIN_PASSWORD: ${GRAFANA_ADMIN_PASSWORD}
      GF_SERVER_ROOT_URL: https://monitoring.example.internal/grafana/
      GF_SERVER_SERVE_FROM_SUB_PATH: "true"
    volumes:
      - grafana_data:/var/lib/grafana
      - ./grafana/provisioning:/etc/grafana/provisioning:ro
    restart: unless-stopped
    networks:
      - backend

volumes:
  postgres_data:
  prometheus_data:
  grafana_data:
  alertmanager_data:

networks:
  frontend:
  backend:
    internal: true
  monitoring-vpn:
    # Configure routing so this network/container can reach the VPN subnets.
    # A Docker network declaration alone does not create VPN routes.
```

**Production note:** The image versions above are illustrative pins, not\
a statement that they are the newest or currently supported versions.\
Verify supported releases, compatibility, and security advisories before\
deployment, then lock tested versions or digests.

## 13.3 VPN routing validation

Before enabling production collection

- Confirm the central host can reach each remote VPN address.

- Confirm the collector container can reach each remote VPN address.

- Confirm routing in both directions.

- Confirm VPN firewall rules permit SSH only from the collector source.

- Confirm DNS resolution if hostnames are used.

- Confirm the container's return route uses the correct interface.

- Test a real SSH handshake from inside the collector container.

If container routing cannot be safely configured, evaluate host\
networking for the collector service with a documented security review.\
Do not assume host networking is automatically the best choice.

## 13.4 Nginx reverse proxy

Configure

- HTTPS only.

- HTTP-to-HTTPS redirect.

- Strong TLS configuration.

- Request size limits.

- Security headers.

- Proxy routes for `/api/` and frontend assets.

- Optional `/grafana/` route restricted to authorized internal users.

- No public route to PostgreSQL, Prometheus, Alertmanager, or actuator endpoints.

For `/api/v1/events`, disable response buffering and set the proxy read timeout longer than the heartbeat interval. Test reconnects and scoped authorization through Nginx. The Compose example shows one key for a test environment. Resolve each host's approved credential reference through the configured secret provider before multi-key rollout. Permit only required traffic to approved service targets and resolvers.

---

# 14. Capacity and Retention

For an initial fleet of approximately 5–50 Linux servers, a reasonable\
central-host starting point is:

| Resource | Starting point |
| - | - |
| CPU | 8 vCPU |
| RAM | 16 GB |
| Storage | 300 GB SSD |
| Collection interval | 60 seconds |
| Prometheus retention | 30 days |
| PostgreSQL backups | Daily, with tested restore |
| Concurrent SSH workers | 5–10 |

These are planning estimates, not guaranteed sizing. Actual resource\
usage depends on metric cardinality, scrape configuration, dashboard\
queries, retention, number of interfaces/mounts, and concurrent users.\
Benchmark before committing production capacity.

Prometheus storage planning should be based on measured active time\
series and sample ingestion rate. Avoid high-cardinality labels.

Retention recommendations

- Prometheus: begin with 30 days; adjust after measuring disk growth.

- Collection history: retain 90 days initially, subject to operational requirements.

- Audit logs: retain according to company policy.

- Incident records: retain according to operational/compliance requirements.

- Backups: encrypt, isolate, and regularly test restores.

---

# 15. Observability of the Monitoring Platform

The monitoring platform itself must be monitored.

Track

- API health and readiness

- Scheduler last-run timestamp

- Number of enabled servers

- Number of queued collection tasks

- Active SSH workers

- Collection duration percentiles

- Collection success/failure rate

- Prometheus scrape health

- PostgreSQL connection pool

- Disk usage of Prometheus and PostgreSQL volumes

- Telegram delivery failures

- Alertmanager webhook failures

Add an independent external check for the central monitoring host. A\
monitoring system cannot reliably report its own total outage.

## 15.1 Platform health dashboard

Show queue depth, oldest pending task, skipped runs, active workers, scheduler lag, P50/P95 collection duration, fresh hosts by group, errors by category and notification backlog age. Include last successful backup, last tested restore, API availability, scrape health, database, Grafana and Alertmanager status. Link each failure to its runbook.

Measure separately at 5, 25 and 50 hosts. Initial engineering goals under normal conditions are P95 queue lag below 5 seconds, P95 core collection below 10 seconds, ordinary dashboard API P95 below 500 ms and Telegram first attempt within 30 seconds of an eligible webhook. Record achieved values and failures with the workload. These are proposed targets pending measurement.

For 50 hosts at 60-second intervals, ten workers averaging 5 seconds per host consume about 42% of worker time. At a 30-second timeout the same fleet demands 250%. Test this scenario and verify bounded admission, visible skipped work, independent probes and automatic recovery. At one recorded event per minute, 50 hosts produce 6.48 million collection records in 90 days before retries. Automate retention and measure index and storage growth.

---

# 16. Backup and Recovery

## 16.1 PostgreSQL

- Perform daily logical or physical backups according to database size\
  and recovery objectives.

- Encrypt backup files.

- Store backups outside the monitoring host.

- Test restore procedures regularly.

- Include Flyway migration state and application configuration in\
  recovery planning.

Example logical backup:

```bash
pg_dump -Fc -h <postgres-host> -U <db-user> -d monitoring_db \
  -f monitoring_db_$(date +%F).dump
```

Example restore into a prepared database:

```bash
pg_restore -h <postgres-host> -U <db-user> \
  -d monitoring_db --clean --if-exists monitoring_db_YYYY-MM-DD.dump
```

Review `--clean` carefully before restoring to a live environment.

## 16.2 Prometheus

- Persist `/prometheus` on durable storage.

- Use Prometheus snapshots or a tested backup approach.

- Do not copy a live TSDB directory using an unsafe filesystem copy.

- If historical metrics can be regenerated only prospectively,\
  document the accepted data-loss window.

## 16.3 Grafana

- Provision dashboards and data sources as code.

- Back up the Grafana volume if users create dashboards through the\
  UI.

- Prefer version-controlled dashboard JSON for repeatable deployments.

## 16.4 Recovery order

1. Restore VPN connectivity and routing.

2. Restore PostgreSQL.

3. Deploy Spring Boot API and verify Flyway/schema.

4. Restore Prometheus data/configuration.

5. Restore Grafana configuration/data.

6. Verify Alertmanager routing.

7. Verify SSH access to a test remote server.

8. Run manual collection.

9. Confirm dashboard freshness and alert delivery.

---

# 17. Implementation Roadmap

| Phase | Deliverables | Acceptance gate |
| - | - | - |
| 0 · Foundation | VPN, network restrictions, dedicated account, host verification, secret references and roles | One approved host passes onboarding. An unknown key fails and a viewer cannot change configuration. |
| 1 · Collector | Batched SSH, parsers, baseline reset, process visibility, service states and bounded scheduling | A 60-second profile produces valid deltas after two samples. Reboot, timeout and partial data are distinguishable. |
| 2 · Inventory | Flyway, server groups, templates, overrides, lifecycle, audit and history | An operator can preview and roll back a template rollout. Configuration survives restart. |
| 3 · Checks and metrics | Independent probes, observations, stable gauges, freshness, rule validation and publication | HTTP, TCP, DNS and TLS fixtures pass. SSH failure cannot fabricate an application outage. |
| 4 · Operations | Alertmanager webhook, incidents, maintenance, silences, outbox, Telegram and in-app notifications | One incident survives severity changes. Maintenance suppresses delivery without losing evidence. |
| 5 · Portal and reports | Angular dashboard, SSE, history, comparison, CSV, Grafana and platform health | Reconnecting clients see correct scope. A report reconciles with known gaps and planned downtime. |
| 6 · Production readiness | Backups, restoration, dependency checks, load tests, resource limits and independent watchdog | Run the section 18 scenarios, complete section 20 and record owners for outstanding operational risks. |

Start with one representative Linux host, expand to a small group with different roles, then test the full target fleet. Keep advanced features outside the release gate.

---

# 18. Testing Strategy

## 18.1 Unit tests

Test

- `/proc/stat` parser

- `/proc/meminfo` parser

- `/proc/net/dev` parser

- `/proc/diskstats` parser

- Filesystem parser with spaces and unusual mount names

- CPU delta calculations

- Network/disk rate calculations

- Counter reset/reboot behavior

- Missing and malformed command output

- Incident fingerprint generation

Use fixture files captured from representative Linux hosts. Remove\
sensitive data before committing fixtures.

## 18.2 Integration tests

Test

- PostgreSQL migrations with Testcontainers

- Server CRUD

- SSH authentication success/failure

- Host-key mismatch rejection

- Command timeout and cancellation

- Partial collection behavior

- Prometheus metric registration/update

- Alertmanager webhook parsing

- Incident deduplication

- Telegram client failure/retry policy

## 18.3 Failure and load tests

Simulate

- Remote host offline

- VPN disconnected

- SSH daemon stopped

- Invalid key

- Changed host key

- Slow command

- Malformed output

- Server reboot/counter reset

- Full worker queue

- PostgreSQL unavailable

- Prometheus unavailable

- Telegram API unavailable

- Spring Boot restart during collection

Verify that

- One failed host does not block the fleet.

- Collection tasks remain bounded.

- No stale values are presented as fresh.

- The next successful sample recovers automatically.

- Notifications are deduplicated.

## 18.4 Standard release acceptance scenarios

| Scenario | Required result |
| - | - |
| A new host has never returned data | Unknown from enablement, warning at two intervals and critical collection alert at five. |
| SSH authentication fails while HTTPS succeeds | Degraded collection, service up, no inferred host outage. |
| SSH succeeds but the required API fails three rounds | Service incident becomes critical. Host reachability remains separate. |
| A mount vanishes while CPU remains available | Missing mount flagged, CPU history continues and no stale disk value triggers a fresh warning. |
| CPU moves from warning to critical, then readings disappear | One incident. No recovery message until fresh evidence or a documented manual resolution. |
| PID is reused or a process disappears | No invalid CPU spike or leaked command arguments. Restricted visibility is explicit. |
| One probe fails while the cache is scraped four times | Failure count increases once. |
| Two windows overlap and a silence extends beyond them | Count the union of maintenance once. Only silence delivery during the remaining muted period. |
| A 60-minute report has 10 planned, 42 up, 3 down and 5 unknown minutes | Availability 93.33%, coverage 90%. All-unknown windows show N/A for availability. |
| Two users subscribe to different groups | Neither sees the other group's events, exports or process details. Revocation ends access. |
| Rule publication fails or an alert webhook is repeated | Last working rules remain active. Repeated delivery creates no second active incident or queued event. |
| Entire VPN fails under a 50-host workload | Queue remains bounded, skipped work is visible, the portal stays usable and collection resumes after recovery. |
| Central host stops | An external watchdog alerts through an independent path. |

---

# 19. Operational Runbooks

## 19.1 Server shows unreachable

1. Check the server's VPN connectivity.

2. Check the central host route to the server VPN IP.

3. Test connectivity from inside the collector container.

4. Verify SSH port and firewall rules.

5. Verify SSH daemon status on the remote server.

6. Verify the monitoring public key is installed.

7. Verify known-hosts entry and host-key fingerprint.

8. Run the server connection test from the portal.

9. Inspect collection history and structured error code.

Do not disable host-key verification as a troubleshooting shortcut.

## 19.2 Metrics are stale but SSH is reachable

1. Check command exit status and stderr.

2. Check whether a required Linux utility is missing.

3. Check parser compatibility with the host distribution.

4. Check worker queue saturation.

5. Check per-server lock/lease state.

6. Check collection timeout configuration.

7. Check application logs for parser errors.

## 19.3 CPU/network metrics show spikes or negative values

1. Confirm counter baselines belong to the same server boot.

2. Confirm elapsed time is positive and measured correctly.

3. Check counter reset/reboot handling.

4. Check whether interfaces/devices are being double counted.

5. Confirm the correct `/proc` fields are parsed.

6. Confirm rate units are consistent.

## 19.4 Telegram notifications are duplicated

1. Check Alertmanager grouping and repeat interval.

2. Check stable incident fingerprint generation.

3. Check the active-incident unique index.

4. Check webhook retry/idempotency handling.

5. Ensure only one alert evaluation system owns the rule.

---

# 20. Production Readiness Checklist

## Network and remote access

- [ ] VPN routes work from the collector container.

- [ ] Remote SSH is not publicly exposed.

- [ ] Firewall allows only the central VPN source.

- [ ] SSH public-key authentication is enabled.

- [ ] Host-key verification is enforced.

- [ ] Monitoring account has least privilege.

- [ ] Private keys are stored outside source control and PostgreSQL.

## Collector

- [ ] Fixed command allowlist is implemented.

- [ ] Connection and command deadlines are enforced.

- [ ] Output size is bounded.

- [ ] Worker pool and queue are bounded.

- [ ] Per-server concurrent collection is prevented.

- [ ] Counter baselines reset on reboot/restart.

- [ ] Rates use actual elapsed time.

- [ ] Partial and failed collection are distinguishable.

- [ ] Stale metrics are visibly marked.

## Data and metrics

- [ ] PostgreSQL migrations are versioned.

- [ ] PostgreSQL stores metadata, not metric samples.

- [ ] Prometheus retention and disk sizing are configured.

- [ ] Metric labels have bounded cardinality.

- [ ] Gauge registration is stable.

- [ ] Prometheus scrape succeeds.

- [ ] Alert rules are tested.

## Application

- [ ] Authentication and RBAC are enabled.

- [ ] Administrative actions are audited.

- [ ] API validation and error responses are consistent.

- [ ] Actuator endpoints are private.

- [ ] Angular handles loading, stale, partial, and no-data states.

- [ ] Grafana access is restricted.

## Operations

- [ ] PostgreSQL backup is automated.

- [ ] Restore has been tested.

- [ ] Prometheus data recovery is documented.

- [ ] Container images are pinned and scanned.

- [ ] Resource limits are configured.

- [ ] Monitoring platform is independently monitored.

- [ ] Runbooks are available to operators.

## Standard monitoring workflows

- [ ] Template inheritance, capability checks, preview and rollback work on representative hosts.

- [ ] Resource, process and service checks run with the dedicated account and report missing capabilities.

- [ ] SSH, host reachability and application status are independently verified.

- [ ] Warning, critical, stale, never-collected, disabled and maintenance states pass fixture tests.

- [ ] Overlapping maintenance and silences preserve incident history and report exclusions.

- [ ] Escalation, delivery retries, acknowledgement and recovery are tested end to end.

- [ ] Live reconnection, cross-group isolation and CSV access are verified.

- [ ] Dashboard totals reconcile with inventory and the sample availability calculation.

- [ ] Normal and overload measurements, restore evidence and watchdog results are recorded.

---

# 21. Final Implementation Decisions

Use the following decisions as the initial implementation baseline:

| Area | Decision |
| - | - |
| Remote monitoring | Agentless SSH and independent endpoint checks |
| Remote software installation | None |
| Network | Private VPN |
| Authentication | SSH public key |
| Host verification | Strict known-hosts |
| Collection interval | 60 seconds |
| Central backend | Spring Boot modular monolith |
| Frontend | Angular + Tailwind |
| Metadata database | PostgreSQL |
| Historical metrics | Prometheus |
| Dashboards | Grafana |
| Alert evaluation | Prometheus rules |
| Alert routing | Alertmanager webhook |
| Incident lifecycle | Spring Boot + PostgreSQL |
| Notifications | In-app and Telegram |
| Deployment | Docker Compose |
| Reverse proxy | Nginx + HTTPS |
| Remote privilege | Dedicated least-privilege account |
| Time-series persistence | Prometheus, not PostgreSQL |
| Remote logs | Out of scope for initial release |

## Recommended build order

Follow the phase gates in section 17. Keep a single source of truth for each rule, store operational metadata in PostgreSQL and retain numerical history in Prometheus. Verify the complete path from host observation through alert delivery and recovery before adding more hosts.

**Definition of done.** An operator can register a Linux server, verify SSH, apply a template and inspect fresh resource, process and service data without installing remote software. They can distinguish a service outage from lost visibility, investigate a chart, manage an incident, schedule maintenance and export a report showing both availability and coverage. Administrators can trace changes, recover the platform and detect a central outage independently. The release is ready for rollout once the acceptance scenarios and checklist have documented results.

# Copy Markdown source

```markdown
# Agentless Server Monitoring Platform

## Standard monitoring · Architecture and implementation specification

**Revision 1.1 · 28 December 2026**  
**Scope** — Standard release for an initial fleet of 5–50 Linux servers. Production rollout depends on the tests in sections 18 and 20.

| Decision | Standard release |
| --- | --- |
| Remote access | Existing SSH over a private VPN, with a dedicated read-only account and no remote installation |
| Collection | Every 60 seconds by default, with independent service checks |
| Application | Java 21, Spring Boot and Gradle with an Angular and Tailwind CSS portal |
| Data | PostgreSQL for operational records, Prometheus for metrics and Grafana for dashboards |
| Alerts | Prometheus rules, Alertmanager routing, in-app incidents and Telegram notifications |
| Deployment | Docker Compose on a central monitoring host behind Nginx |

[Release scope](#13-standard-release-scope) · [Health states](#412-server-health-states) · [Alert defaults](#85-alert-rules) · [Roadmap](#17-implementation-roadmap) · [Release checklist](#20-production-readiness-checklist)

---

# 1. Executive Summary

This document defines a production-oriented internal monitoring platform
for collecting infrastructure metrics from multiple Linux servers
without installing monitoring agents, exporters, or other monitoring
software on those servers.

A central monitoring platform connects to each remote server over the
private VPN using SSH public-key authentication. It executes a small,
fixed set of read-only Linux commands and reads standard Linux `/proc`
files. The collector parses the results, calculates rates from counter
deltas, updates the latest metrics cache, and exposes those metrics
through the Spring Boot Prometheus endpoint.

Prometheus scrapes the Spring Boot endpoint and stores time-series
history. Grafana provides dashboards. PostgreSQL stores server
inventory, configuration, collection history, alert definitions,
incidents, and audit records. The platform can send notifications
through the portal and Telegram.

The SSH collector measures the host. Separate checks measure whether a service answers from the monitoring network. Operators can investigate a failed application even while its server appears healthy. Prometheus evaluates thresholds, Alertmanager groups and routes alerts, and Spring Boot records incidents and delivers notifications.

No monitoring agent is installed on remote servers. Remote servers
retain their existing SSH daemon and standard Linux utilities.

## 1.1 Goals

-   Monitor multiple Linux servers from one internal platform.
-   Collect CPU, memory, disk, network, uptime, and collection-health
    metrics.
-   Collect host metrics every 60 seconds by default and record the observation time for each family.
-   Use VPN-only network connectivity.
-   Use SSH public-key authentication.
-   Avoid installing agents/exporters on existing production servers.
-   Provide historical charts, alerting, incident tracking, and Telegram
    notifications.
-   Support onboarding, disabling, grouping, and decommissioning
    servers.
-   Be maintainable by an internal engineering/DevOps team.

## 1.2 Non-goals and limitations

SSH snapshots can miss short events. A 15-second Prometheus scrape does not add remote observations. Service checks continue during SSH failures when their own network path works. Show a coverage gap when a kernel, tool or account cannot provide a requested field. Keep remote commands read-only.

## 1.3 Standard release scope

The standard release must implement each module below. Operators enable checks according to host capabilities and business needs. A host can run the Linux template without running a web server or exposing new ports.

| Module | What an operator can do | Specification |
| --- | --- | --- |
| Fleet overview | Find affected servers, top consumers and open incidents from a filtered dashboard | `11.2` |
| Inventory and templates | Register a host, test access, assign checks and see effective overrides | `5.6`, `7.4`, `11.3` |
| Resources and processes | Inspect CPU, memory, filesystems, disk I/O, network and a limited process snapshot | `4`, `6` |
| Services and availability | Separate host access, local service state and endpoint results | `4.12`, `10` |
| History and comparison | Compare hosts in the same time window and see gaps and incidents | `11.4`, `12` |
| Alerts and notifications | Tune thresholds, test delivery and follow alert history | `8`, `9` |
| Incidents and maintenance | Assign, acknowledge and resolve incidents, then review planned downtime | `9` |
| Reports | Export availability, usage, downtime and response times with coverage | `11.6` |
| Access and audit | Control operational actions and trace configuration changes | `3.6`, `7` |
| Platform health | Diagnose scheduler delays, collection failures and delivery problems | `15` |

**Later releases.** V2 can add database internals, container metrics, dependency maps, alert correlation, forecasts, centralized logs and contractual SLA reporting. V3 can add distributed collectors, high availability, tenant isolation and anomaly detection. These features do not block the standard release.

---

# 2. Architecture Overview

## 2.1 High-level architecture

~~~mermaid
flowchart TB
    subgraph VPN["Private VPN Network"]
        subgraph REMOTE["Existing Remote Linux Servers"]
            S1["Server 01 · Existing SSH daemon"]
            S2["Server 02 · Existing SSH daemon"]
            S3["Server 03 · Existing SSH daemon"]
            SN["Server N · Existing SSH daemon"]
        end

        subgraph CENTRAL["Central Monitoring Host"]
            NGINX["Nginx · TLS / Reverse Proxy"]
            FE["Angular Portal"]
            API["Spring Boot API · SSH Collector + Scheduler"]
            CACHE["Latest Metrics Cache · In-memory / Redis optional"]
            PG[("PostgreSQL · Inventory / Incidents / Audit")]
            PROM["Prometheus · Time-series database"]
            GRAF["Grafana · Dashboards"]
            AM["Alertmanager · Notification routing"]
            TG["Telegram Bot API"]
        end
    end

    NGINX --> FE
    NGINX --> API
    API -->|"SSH read-only commands every 60s"| S1
    API -->|"SSH read-only commands every 60s"| S2
    API -->|"SSH read-only commands every 60s"| S3
    API -->|"SSH read-only commands every 60s"| SN
    API -->|"Independent checks"| ENDPOINTS["Approved service endpoints"]
    API --> CACHE
    API --> PG
    PROM -->|"Scrape /actuator/prometheus every 15s"| API
    PROM --> AM
    AM -->|"Webhook / notification"| API
    API --> TG
    GRAF --> PROM
    FE -->|"REST API and SSE"| API
~~~

## 2.2 Component responsibilities

| Component | Responsibility | Persistent state |
| --- | --- | --- |
| Angular portal | Inventory, live dashboards, incidents, reports and settings | User preferences if enabled |
| Nginx | TLS, reverse proxy, access restrictions and event streams | Certificates and configuration |
| Spring Boot API | Scheduling, access control, inventory, reports, incident lifecycle and Telegram delivery | PostgreSQL |
| SSH collector | Read approved host data in one session per run | Latest values and counter baselines in memory |
| Probe workers | Run approved service checks independently of SSH | Definitions in PostgreSQL, metrics in Prometheus |
| PostgreSQL | Inventory, templates, maintenance, rules, incidents, history and audit | Database volume |
| Prometheus | Store metric history and evaluate alert rules | Time-series volume and provisioned rules |
| Grafana | Visualize metric history | Provisioned dashboards and volume |
| Alertmanager | Group and route firing and resolved alerts | Persistent state volume |
| VPN | Provide private connectivity | VPN configuration |
| Telegram | Deliver operational messages | Delivery attempts recorded by the API |

## 2.3 Data ownership

Use one authoritative store for each type of data:

-   Server configuration and lifecycle: PostgreSQL.
-   Incident records and acknowledgements: PostgreSQL.
-   Latest values: in-memory cache in the Spring Boot process for a
    single-instance MVP; use Redis or a shared store if multiple API
    replicas are introduced.
-   Historical metric samples: Prometheus.
-   Dashboard definitions: provisioned Grafana configuration or
    Grafana's persistent volume.
-   SSH private keys: secret mount or secret manager, never plain text
    in PostgreSQL.

Do not write every 60-second metric sample into PostgreSQL. Prometheus
is the time-series store.

---

# 3. Network and Security Design

## 3.1 Network topology

1.  Deploy the central monitoring host inside the private infrastructure
    or a secured cloud network.
2.  Connect the central host to remote server networks through the
    existing VPN.
3.  Ensure the Spring Boot container can route to the remote VPN
    subnets.
4.  Permit SSH from the central monitoring VPN address only.
5.  Do not expose remote SSH ports to the public internet.
6.  Expose the user portal only through Nginx over HTTPS.
7.  Keep PostgreSQL, Prometheus, Grafana, and internal API ports on
    private Docker networks.

**Important:** A VPN route configured on the host is not automatically
available to every Docker container. Validate routing and firewall rules
from inside the actual collector container.

## 3.2 Port matrix

| Source | Destination | Port | Purpose |
| --- | --- | --- | --- |
| Internal users | Nginx | TCP 443 | Portal/API HTTPS |
| Nginx | Angular container | Internal HTTP | Frontend |
| Nginx | Spring Boot | Internal HTTP | API |
| Spring Boot | Remote servers | TCP 22 or configured SSH port | Agentless collection |
| Spring Boot | PostgreSQL | TCP 5432 | Metadata |
| Prometheus | Spring Boot | TCP 8080 | Metrics scrape |
| Grafana | Prometheus | TCP 9090 | Dashboard queries |
| Alertmanager | Spring Boot | Configured webhook port/path | Alert delivery |
| Probe workers | Approved endpoints and resolvers | Per approved check | Independent service checks |
| Spring Boot | Telegram API | TCP 443 outbound | Notifications |

Only publish the Nginx HTTPS port to the user network. Do not publish
PostgreSQL, Prometheus, Grafana, or Spring Boot ports publicly.

## 3.3 SSH identity and access

Create a dedicated low-privilege account on each remote Linux server,
for example `monitoring`.

Recommended properties

- Public-key authentication only.
- No interactive password login.
- No sudo privileges.
- No write access to application directories.
- No access to private application secrets.
- Read-only access to the required system information.
- Restrict source address to the central monitoring VPN IP.
- Verify host keys using a managed `known_hosts` file.

For stronger hardening, use an SSH forced-command wrapper and a
restricted account. The wrapper should accept only a small set of
predefined collection operations. Validate the exact OpenSSH
restrictions against the target distributions before rollout.

Avoid these configurations

- Disabled SSH host-key verification.
- Private keys in source control.
- Unencrypted private keys in PostgreSQL.
- Shell commands built by concatenating server-provided strings.
- Broad `sudo NOPASSWD: ALL`.
- An unauthenticated Docker API over TCP.

## 3.4 Secret management

Choose a secret manager first. Where that is unavailable, use a protected secret mount or a dedicated service for encrypted credentials.

PostgreSQL should store a credential reference, not the private key
itself.

For example, map `ssh_username = "monitoring"` to `credential_reference = "secret/monitoring/prod/ssh-key-01"`.

Rotate keys periodically and immediately after suspected compromise.
Keep an auditable record of key rotation.

## 3.5 Application security

-   Authenticate portal users using the organization's approved identity
    provider or a securely managed internal identity system.
-   Enforce role-based authorization: viewer, operator, administrator.
-   Require CSRF protection where cookie-based authentication is used.
-   Validate all server registration fields.
-   Apply rate limits to sensitive administrative endpoints.
-   Audit server creation, credential changes, rule changes,
    acknowledgements, and user access.
-   Restrict actuator exposure to health and Prometheus endpoints on
    private networks.
-   Keep dependencies patched and pin container image versions/digests.
-   Encrypt backups and restrict access to them.

## 3.6 Permissions and audit

| Action | Viewer | Operator | Administrator |
| --- | --- | --- | --- |
| Read permitted dashboards, incidents, history and reports | Yes | Yes | Yes |
| View a process snapshot or request collection | No | Yes | Yes |
| Register and edit servers, assign approved templates and configure checks | No | Yes | Yes |
| Acknowledge, assign, investigate or resolve incidents | No | Yes | Yes |
| Manage scoped rules, silences and maintenance | No | Yes | Yes |
| Publish templates, manage credentials, users and platform settings | No | No | Yes |
| Review administrative audit history and decommission servers | No | No | Yes |

Apply permissions to the API, exports, live events and dashboard links. Enforce group scope on every requested server. Record actor, affected resource, action, outcome, UTC time and redacted changes. Operators may select an authorized credential reference without reading the private key. Keep credentials, process arguments and probe bodies out of audit records.

---

# 4. Remote Metric Collection Design

## 4.1 Collection schedule

-   Default host interval is **60 seconds**.
-   Scheduler starts after application readiness.
-   Each server collection runs in a bounded worker pool.
-   Each server must have at most one active collection at a time.
-   Each SSH connection and command has a deadline.
-   Collection results are timestamped.
-   Prometheus scrapes the central API every 15 seconds, but the remote
    values update only at their configured intervals.

Do not interpret a 15-second Prometheus scrape as a new remote
measurement. It may be the same latest sample until the next successful
SSH collection.

## 4.2 Collection flow

~~~mermaid
sequenceDiagram
    participant Scheduler
    participant Worker as Collection Worker
    participant DB as PostgreSQL
    participant SSH as Remote SSH
    participant Cache as Metrics Cache
    participant Prom as Prometheus

    Scheduler->>DB: Load enabled servers
    DB-->>Scheduler: Server configuration
    Scheduler->>Worker: Submit bounded collection task
    Worker->>Worker: Acquire per-server lock
    Worker->>SSH: Connect using verified host key
    Worker->>SSH: Authenticate with SSH key
    Worker->>SSH: Execute allowlisted read-only commands
    SSH-->>Worker: Raw command output
    Worker->>Worker: Parse counters and gauges
    Worker->>Worker: Calculate rates from previous counters
    Worker->>Cache: Update latest metrics and success timestamp
    Worker->>DB: Save collection result
    Worker->>Worker: Release per-server lock
    Prom->>Cache: Scrape /actuator/prometheus
    Cache-->>Prom: Current metric values
~~~

## 4.3 Collection stages

1.  Load enabled server configuration.
2.  Acquire a per-server lock or lease.
3.  Create SSH client with known-host verification enabled.
4.  Connect to the server VPN IP and SSH port.
5.  Authenticate using the configured SSH key.
6.  Execute only predefined read-only collection operations.
7.  Capture stdout, stderr, exit code, and execution duration.
8.  Parse the raw output.
9.  Compare counter values with the previous successful sample.
10. Calculate rates using actual elapsed time.
11. Update valid observations and apply the core success policy in section 6.6.
12. Record collection success or failure.
13. Release the lock and close SSH resources.

If any required command fails, record a structured collection error.
Apply the per-family policy in section 6.6.

## 4.4 Linux data sources

| Metric | Data source | Type |
| --- | --- | --- |
| CPU time counters | `/proc/stat` | Counter |
| Load average | `/proc/loadavg` | Gauge |
| Memory | `/proc/meminfo` | Gauge |
| Filesystem usage | `findmnt` and/or `df` | Gauge |
| Disk I/O | `/proc/diskstats` | Counter |
| Network I/O | `/proc/net/dev` | Counter |
| Uptime | `/proc/uptime` | Gauge |
| Process summary | Fixed `ps` or `/proc` | Snapshot |
| Service health | Local and remote checks | Probe result |

Use standard Linux utilities already present on the remote host.
Validate availability and output format during server onboarding.

## 4.5 CPU calculation

Read the aggregate `cpu` row from `/proc/stat`. It contains cumulative
time counters.

For two samples calculate `deltaTotal = currentTotal - previousTotal` and `deltaIdle = currentIdle - previousIdle`.

Calculate CPU utilization as follows.

~~~text
cpu_usage_percent = 100 * (1 - deltaIdle / deltaTotal)
~~~

Use the aggregate and each numbered CPU row. Sum deltas of user, nice, system, idle, iowait, irq, softirq and steal once. Exclude guest fields already counted in user or nice. For this platform, `deltaIdle` includes idle and iowait. Report iowait separately. Export ratios in [0, 1] and multiply by 100 once for display. Omit invalid or nonpositive total deltas and reset changed baselines. Include user, system, idle, iowait, steal and 1/5/15-minute load averages.

## 4.6 Memory calculation

Read `/proc/meminfo`.

Recommended Linux memory utilization:

~~~text
used_memory_bytes = MemTotal - MemAvailable
memory_usage_percent = used_memory_bytes / MemTotal * 100
~~~

Use `MemAvailable`, not merely `MemFree`, because Linux uses
otherwise-free memory for cache and buffers.

## 4.7 Filesystem calculation

Use a stable filesystem inventory and report usage per mount point.

~~~text
used_bytes = total_bytes - free_bytes
disk_usage_percent = 100 * used_bytes / (used_bytes + available_bytes)
~~~

Recommendations

- Exclude pseudo filesystems such as `proc`, `sysfs`, `tmpfs`, `devtmpfs`, and other non-persistent virtual filesystems.
- Keep each mount point as a separate time series.
- Do not sum all mount points into a single total; bind mounts and overlays can double-count storage.
- Handle mount paths containing spaces safely. Plain whitespace splitting of `df` output is not robust.
- Prefer structured `findmnt --json` output when supported, or a carefully tested escaped-output parser.
- Treat zero-sized or unavailable filesystems as a parse/collection condition rather than dividing by zero.

## 4.8 Disk I/O calculation

Read `/proc/diskstats`.

For each selected block device

- Read cumulative sectors read/written and I/O time counters.
- Compare with the previous sample.
- Convert sectors to bytes using the kernel's documented sector unit.
- Divide deltas by actual elapsed seconds to get bytes/second.

Avoid double counting

- Do not sum both a physical disk and all its partitions.
- Handle device-mapper, RAID, loop, and virtual devices deliberately.
- Start with a configurable allowlist or device-selection policy.
- Keep device labels stable.

## 4.9 Network throughput calculation

Read `/proc/net/dev`.

For each selected interface

- Read cumulative RX bytes and TX bytes.
- Calculate counter deltas.
- Divide by actual elapsed seconds.
- Convert to Mbps:

~~~text
mbps = bytes_per_second * 8 / 1_000_000
~~~

Avoid double counting

- Exclude loopback by default.
- Be deliberate about bridges, veth pairs, bonds, VLANs, and physical interfaces.
- Do not sum interfaces that represent the same traffic at multiple layers.
- Keep interface labels stable and configurable.

## 4.10 Uptime and restart detection

Read `/proc/uptime` and the boot ID when available. A changed boot ID, or a substantial uptime decrease when the ID is unavailable, starts a new baseline. Record a reboot event, clear previous CPU, disk, network and process counters, and wait for a second valid observation before publishing rates.

## 4.11 Stale data handling

Keep the last attempt, last successful core collection, last valid observation per measurement and last probe result separately. Persist the time monitoring was enabled. Before the first success, calculate age from enablement and show **Unknown**. Do not invent a successful timestamp. On re-enable start a new observation period.

For a 60-second schedule, warn at 120 seconds and mark collection critically stale at 300 seconds. For other schedules use two and five expected intervals. Preserve last-known values with their age for diagnosis. Exclude failed, missing or expired values from live totals and threshold evaluation. Mark chart gaps from missed observations even if Prometheus scraped the cache repeatedly.

## 4.12 Server health states

Keep host access, collection quality, service availability and administrative state as separate fields. The inventory shows one primary state using the first matching row and displays all contributing reasons on the detail page.

| State | Condition |
| --- | --- |
| Disabled | Monitoring is off. Stop scheduled checks and exclude this period from coverage. |
| Maintenance | An approved window is active. Keep the underlying health visible. |
| Unreachable | Configured independent host reachability checks have all failed for three consecutive rounds with no contradictory success. |
| Critical | A fresh required service or resource has a critical condition. |
| Unknown | No usable current evidence exists, including a host awaiting its first collection. |
| Degraded | Only partial evidence remains, a required check is missing, or SSH failed while a service still answers. |
| Warning | A warning threshold has been sustained without a higher-priority condition. |
| Healthy | Required checks have fresh valid results and no condition above applies. |

An SSH authentication error indicates a collection problem. A failing HTTP endpoint indicates a service problem. Neither alone establishes a host outage. A stale-data incident may itself be critical while the host's primary state is unknown.

## 4.13 Required measurements and collection profiles

| Family | Default cadence | Measurements |
| --- | --- | --- |
| CPU and memory | 60 s | Aggregate and per-core times, load, total, used, available, cache, buffers, swap total and used |
| Filesystem | 60 s | Size, used, free, available, read-only state and inode usage by selected mount |
| Block devices | 60 s | Read/write bytes per second, operations per second and mean latency by direction |
| Network | 60 s | Interface state, receive/transmit rates, error and drop deltas by interface |
| Processes | 120 s | Running, sleeping, zombie and total counts, top ten by CPU and resident memory, required process presence |
| Services | 60 s | Selected systemd unit states where supported and independently scheduled endpoint results |
| Identity | Onboarding, reboot and hourly | Hostname, distribution, kernel, architecture, CPU model, core count, RAM, storage and timezone |
| Optional diagnostics | When supported | Linux pressure, swap activity, time offset, TCP states, temperature and hardware health |

Distinguish filesystem free blocks from space available to unprivileged users. Use the same convention for inodes and omit ratios with zero denominators. Divide completed I/O deltas by elapsed seconds for IOPS. Divide accumulated read or write time deltas by matching completions for mean latency. With no completions, show latency as unavailable.

For interval CPU ranking, match process ID and start time across snapshots. Label CPU as a percentage of one logical core, which may exceed 100% for threaded work. Mark first samples as warming up. Limit collection to visible processes and label restricted results. Show PID, short executable name, state, CPU, resident memory, uptime and thread count when available. Keep the latest bounded snapshot in memory. Never collect full arguments or environment variables. Persist only aggregate metrics and configured check results. Process termination and service restarts are outside scope.

---

# 5. Spring Boot Backend Design

## 5.1 Technology baseline

-   Java 21
-   Spring Boot 3.x, selecting a currently supported compatible release
    at implementation time
-   Gradle
-   Spring Web
-   Spring Validation
-   Spring Data JPA
-   Spring JDBC for reporting/complex queries where appropriate
-   Spring Actuator
-   Micrometer Prometheus registry
-   Flyway
-   PostgreSQL driver
-   SSHJ or another actively maintained SSH library
-   JUnit 5 and Testcontainers for integration tests

Verify dependency versions and security advisories before locking the
production dependency catalog. Do not use floating dependency versions.

## 5.2 Suggested project structure

~~~text
server-monitoring/
├── monitoring-api/
│   ├── build.gradle
│   └── src/
│       ├── main/
│       │   ├── java/com/company/monitoring/
│       │   │   ├── MonitoringApplication.java
│       │   │   ├── config/
│       │   │   │   ├── AsyncConfig.java
│       │   │   │   ├── SecurityConfig.java
│       │   │   │   ├── SshConfig.java
│       │   │   │   └── MetricsConfig.java
│       │   │   ├── common/
│       │   │   │   ├── api/
│       │   │   │   ├── exception/
│       │   │   │   └── audit/
│       │   │   ├── server/
│       │   │   │   ├── controller/
│       │   │   │   ├── service/
│       │   │   │   ├── repository/
│       │   │   │   ├── model/
│       │   │   │   └── dto/
│       │   │   ├── collector/
│       │   │   │   ├── scheduler/
│       │   │   │   ├── worker/
│       │   │   │   ├── ssh/
│       │   │   │   ├── command/
│       │   │   │   ├── parser/
│       │   │   │   ├── calculation/
│       │   │   │   └── dto/
│       │   │   ├── metrics/
│       │   │   │   ├── registry/
│       │   │   │   ├── cache/
│       │   │   │   └── endpoint/
│       │   │   ├── alert/
│       │   │   ├── incident/
│       │   │   ├── notification/
│       │   │   ├── probe/
│       │   │   └── report/
│       │   └── resources/
│       │       ├── application.yml
│       │       └── db/migration/
│       └── test/
│           └── java/com/company/monitoring/
├── monitoring-frontend/
├── infrastructure/
│   ├── docker-compose.yml
│   ├── nginx/
│   ├── postgres/
│   ├── prometheus/
│   │   ├── prometheus.yml
│   │   └── rules/
│   ├── alertmanager/
│   └── grafana/
│       ├── provisioning/
│       └── dashboards/
├── deployment/
│   ├── scripts/
│   ├── backup/
│   └── systemd/
└── docs/
    ├── architecture.md
    ├── operations-runbook.md
    └── onboarding-remote-server.md
~~~

## 5.3 Backend module responsibilities

| Module | Responsibility |
| --- | --- |
| `server` and `template` | Inventory, lifecycle, group assignment, approved check definitions and effective configuration |
| `collector` and `metrics` | Bounded scheduling, SSH, parsing, cache, freshness and gauges |
| `probe` | Independent endpoint checks and results |
| `alert` and `maintenance` | Rule validation, publication, scoped windows and silences |
| `incident` and `notification` | Incident history, assignment, escalation, in-app inbox, delivery queue and Telegram |
| `report` and `realtime` | Bounded historical queries, reports, CSV and live events |
| `common` and `audit` | Authentication, scope checks, audit, validation, responses and errors |

## 5.4 API response contract

Use a consistent response envelope:

~~~json
{
  "success": true,
  "code": "SUCCESS",
  "message": "Request completed",
  "error": null,
  "payload": {}
}
~~~

For errors:

~~~json
{
  "success": false,
  "code": "SERVER_NOT_FOUND",
  "message": "The requested server does not exist",
  "error": {
    "details": []
  },
  "payload": null
}
~~~

## 5.5 Core REST endpoints

### Dashboard

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | `/api/v1/dashboard/overview` | Fleet totals and current status |
| GET | `/api/v1/dashboard/health-summary` | Counts for all primary states |

### Servers

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | `/api/v1/servers` | Search/filter/paginate server inventory |
| POST | `/api/v1/servers` | Register a server |
| GET | `/api/v1/servers/{id}` | Server details |
| PUT | `/api/v1/servers/{id}` | Update server configuration |
| PATCH | `/api/v1/servers/{id}/status` | Enable/disable monitoring |
| DELETE | `/api/v1/servers/{id}` | Decommission according to retention policy |
| POST | `/api/v1/servers/{id}/test-connection` | Test SSH connectivity and permissions |
| POST | `/api/v1/servers/{id}/collect-now` | Trigger an authorized manual collection |

### Metrics and probes

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | `/api/v1/servers/{id}/metrics/latest` | Latest metric snapshot |
| GET | `/api/v1/servers/{id}/storage` | Filesystem inventory/latest usage |
| GET | `/api/v1/servers/{id}/network` | Interface inventory/latest throughput |
| GET | `/api/v1/servers/{id}/collection-history` | Recent collection results |
| GET | `/api/v1/servers/{id}/probes` | Service check results |

### Alerts and incidents

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | `/api/v1/alert-rules` | List alert rules |
| POST | `/api/v1/alert-rules` | Create a rule |
| PUT | `/api/v1/alert-rules/{id}` | Update a rule |
| PATCH | `/api/v1/alert-rules/{id}/status` | Enable/disable a rule |
| GET | `/api/v1/incidents` | Search incidents |
| GET | `/api/v1/incidents/{id}` | Incident details/history |
| PATCH | `/api/v1/incidents/{id}/acknowledge` | Acknowledge incident |
| PATCH | `/api/v1/incidents/{id}/resolve` | Resolve incident |

### Operations

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | `/api/v1/health/summary` | Application collection health |
| GET | `/api/v1/audit-logs` | Administrative audit history |

Keep `/actuator/prometheus` private and scrape-only. Do not expose it
through public ingress.

## 5.6 Standard workflows

The following paths use the `/api/v1` prefix. Enforce the same group permissions for bulk queries, single-server calls and streams.

| Method and path | Contract |
| --- | --- |
| `GET /servers/{id}/processes` | Return the latest authorized snapshot, observation time, visibility and ranking basis. |
| `GET /servers/{id}/effective-config` | Explain inherited checks, revision, overrides, expected cadence and unsupported capabilities. |
| `GET /templates`, `POST /templates`, `PUT /servers/{id}/template` | List, publish an immutable revision and assign a revision with validated overrides. |
| `POST /servers/{id}/probes`, `PUT /servers/{id}/probes/{probeId}` | Create or edit a bounded check, including expected result, timeout and enabled state. |
| `GET /metrics/range` | Accept approved metric keys, server IDs, start, end and step. Return unit, series, timestamps and missing intervals. |
| `GET /events` | Stream authorized changes using Server-Sent Events (SSE). Support snapshot refresh after disconnection. |
| `GET /maintenance-windows`, `POST /maintenance-windows`, `PATCH /maintenance-windows/{id}` | List, schedule or cancel a window with scope, start, end, reason and author. |
| `POST /silences`, `POST /notifications/test` | Temporarily mute selected notifications or test an approved destination. |
| `PATCH /incidents/{id}/assign`, `POST /incidents/{id}/history` | Assign an owner, start investigation or add a note. Return a version for concurrent edits. |
| `GET /notifications`, `GET /incidents/{id}/deliveries` | Show the in-app inbox and delivery outcomes. |
| `GET /reports/{kind}` | Return a filtered report as JSON or CSV with time zone, coverage and exclusions. |

Use UTC instants and half-open ranges `[start, end)`. Bound server count, lookback and returned points. Reject arbitrary queries and unapproved metric keys. Use a request ID for retried mutations and a version check for conflicting edits. A stale version returns HTTP 409. Never retry manual collection by adding duplicate queued work.

---

# 6. SSH Collector Implementation Specification

## 6.1 Collector interfaces

Keep SSH transport, command execution, parsing, and calculations
separate.

~~~java
public interface RemoteCommandExecutor {
    CommandResult execute(
        ServerConnection server,
        CollectionCommand command
    );
}
~~~

~~~java
public record CommandResult(
    String stdout,
    String stderr,
    Integer exitCode,
    long durationMillis
) {}
~~~

~~~java
public interface MetricParser {
    ParsedHostMetrics parse(CollectionCommandOutput output);
}
~~~

~~~java
public interface MetricsCalculator {
    CalculatedHostMetrics calculate(
        ParsedHostMetrics current,
        ParsedHostMetrics previous,
        Duration elapsed
    );
}
~~~

A command definition must be selected from a fixed enum or allowlist.
Never accept arbitrary shell commands from the API or database.

## 6.2 SSH session lifecycle

The SSH client must meet these requirements.

- Load a managed `known_hosts` file.
- Reject unknown or changed host keys.
- Use configured connect and command deadlines.
- Authenticate with a key from a secret mount/secret manager.
- Close command channels, sessions, and clients in `finally`/try-with-resources style.
- Capture stdout, stderr, and exit status.
- Bound output size.
- Enforce a total task deadline, not merely a socket read timeout.
- Stop work when the task deadline expires.

**Implementation warning:** A blocking stream read such as
`transferTo()` can block before a later `join(timeout)` is reached. A
timeout applied after a blocking read does not protect that read.
Execute command reading under a bounded deadline using a carefully
tested asynchronous/channel-read strategy, and cancel/close the SSH
channel when the deadline expires.

## 6.3 Suggested command allowlist

The exact command set should be validated against the supported Linux
distributions.

| Operation | Data source / command |
| --- | --- |
| CPU | Read `/proc/stat` |
| Load | Read `/proc/loadavg` |
| Memory | Read `/proc/meminfo` |
| Uptime | Read `/proc/uptime` |
| Network | Read `/proc/net/dev` |
| Disk I/O | Read `/proc/diskstats` |
| Filesystems | `findmnt --json` or a tested `df` strategy |
| Processes | Fixed `ps` fields or approved `/proc` reads |
| System identity | Fixed `uname` and selected OS release fields |
| Boot identity | Read `/proc/sys/kernel/random/boot_id` if available |
| Local services | Fixed read-only unit-state operation |

Prefer a forced-command wrapper that exposes logical operations such as
`collect-cpu`, `collect-memory`, and `collect-storage`, rather than
granting unrestricted shell access. The wrapper must validate arguments
and return predictable machine-readable output.

## 6.4 Scheduling and concurrency

Use a dedicated scheduler and worker service. Do not call an `@Async`
method from another method in the same Spring bean and expect Spring
proxying to apply. A self-invocation bypasses the proxy.

Distribute host start times across the interval. Admit at most one pending or running collection per host, including manual requests. Recheck enablement after acquiring the lock. Run all due read-only operations in a single authenticated session with separate results and bounded output. Release the lock in a finalizer.

Expire superseded tasks and count skipped intervals. Back off repeated transport failures with jitter and a configurable cap, then reset on success. Continue independent probes and freshness timers. Use separate bounded pools so a slow SSH session cannot starve service checks.

Start with 5 core workers, 10 maximum workers and a queue capacity of 100 for 5–50 servers. Allow one active collection per host. Set an SSH connect timeout of 5 seconds, a command timeout of 10 seconds and an overall task deadline of 30 seconds.

Benchmark and tune these values using real server response times. Do not
create an unbounded thread pool or queue.

For multiple Spring Boot replicas, an in-memory lock is insufficient.
Use a distributed scheduler/lease mechanism (for example, a database
lease table or a dedicated distributed scheduler) so two replicas do not
collect the same server simultaneously.

## 6.5 Counter baseline storage

Counter-based metrics require previous values. Store baselines keyed by

- server ID
- metric family
- device/interface identifier
- boot identity or uptime generation

Use a monotonic clock for elapsed duration inside one collector process
where possible. Persisting raw baselines across process restarts is
optional; it is safer to discard the baseline after restart and wait for
the next sample.

If the server rebooted, the device changed, or a counter decreased,
reset that baseline and omit the rate for that interval.

## 6.6 Partial collection policy

| Outcome | Persistence and freshness |
| --- | --- |
| Complete | Set `success=true` and `partial_success=false`. Advance the core timestamp and all valid observations. |
| Partial | Set `success=false` and `partial_success=true`. Save failed families and advance only valid observations. Advance the core timestamp only if all required core families succeeded. |
| Failed | Set both flags false. Preserve prior timestamps, record the error category and invalidate affected live readings. |

The Linux template requires CPU, memory, selected mounts, disk, network and uptime as core families. A missing scheduled process snapshot is partial. A disabled or unsupported optional check is recorded as such and skipped. A required but unsupported check must be addressed during onboarding. A first counter baseline is a successful read with an unavailable rate.

---

# 7. PostgreSQL Database Design

Use PostgreSQL for configuration and operational records. Use Flyway
migrations. Set JPA schema generation to `validate`, not `update`.

## 7.1 Entity relationship overview

~~~mermaid
erDiagram
    SERVER_GROUPS ||--o{ SERVERS : contains
    SERVERS ||--o{ COLLECTION_HISTORY : produces
    SERVERS ||--o{ SERVER_PROBES : has
    ALERT_RULES ||--o{ INCIDENTS : triggers
    SERVERS ||--o{ INCIDENTS : experiences
    INCIDENTS ||--o{ INCIDENT_HISTORY : records
    USERS ||--o{ INCIDENT_HISTORY : performs
    USERS ||--o{ AUDIT_LOGS : creates
~~~

## 7.2 Core schema

The following is a starting migration. Review naming, retention,
user/identity integration, and ownership before production rollout.

~~~sql
CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE server_groups (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_code VARCHAR(80) NOT NULL UNIQUE,
    group_name VARCHAR(150) NOT NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE servers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID REFERENCES server_groups(id),
    server_code VARCHAR(80) NOT NULL UNIQUE,
    server_name VARCHAR(150) NOT NULL,
    hostname VARCHAR(255),
    vpn_ip INET NOT NULL,
    ssh_port INTEGER NOT NULL DEFAULT 22,
    environment VARCHAR(40) NOT NULL,
    operating_system VARCHAR(100),
    location VARCHAR(150),
    ssh_username VARCHAR(100) NOT NULL,
    credential_reference VARCHAR(255) NOT NULL,
    collection_interval_seconds INTEGER NOT NULL DEFAULT 60,
    connect_timeout_ms INTEGER NOT NULL DEFAULT 5000,
    command_timeout_ms INTEGER NOT NULL DEFAULT 10000,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(30) NOT NULL DEFAULT 'UNKNOWN',
    last_seen_at TIMESTAMPTZ,
    last_collection_at TIMESTAMPTZ,
    last_success_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_servers_ssh_port CHECK (ssh_port BETWEEN 1 AND 65535),
    CONSTRAINT ck_servers_collection_interval CHECK (collection_interval_seconds >= 30),
    CONSTRAINT ck_servers_status CHECK (
        status IN ('UNKNOWN', 'HEALTHY', 'WARNING', 'CRITICAL', 'UNREACHABLE', 'DISABLED')
    )
);

CREATE INDEX idx_servers_group_id ON servers(group_id);
CREATE INDEX idx_servers_enabled_status ON servers(enabled, status);
CREATE INDEX idx_servers_vpn_ip ON servers(vpn_ip);

CREATE TABLE collection_history (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    server_id UUID NOT NULL REFERENCES servers(id) ON DELETE CASCADE,
    collection_started_at TIMESTAMPTZ NOT NULL,
    collected_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    success BOOLEAN NOT NULL,
    partial_success BOOLEAN NOT NULL DEFAULT FALSE,
    duration_ms INTEGER,
    error_code VARCHAR(80),
    error_message TEXT,
    failed_metric_families JSONB,
    CONSTRAINT ck_collection_duration CHECK (duration_ms IS NULL OR duration_ms >= 0)
);

CREATE INDEX idx_collection_server_time
    ON collection_history(server_id, collected_at DESC);

CREATE INDEX idx_collection_failures
    ON collection_history(collected_at DESC)
    WHERE success = FALSE;

CREATE TABLE alert_rules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    rule_code VARCHAR(100) NOT NULL UNIQUE,
    rule_name VARCHAR(150) NOT NULL,
    metric_name VARCHAR(150) NOT NULL,
    operator VARCHAR(20) NOT NULL,
    threshold NUMERIC(20, 6) NOT NULL,
    duration_seconds INTEGER NOT NULL DEFAULT 300,
    severity VARCHAR(20) NOT NULL,
    scope JSONB,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_alert_operator CHECK (
        operator IN ('GT', 'GTE', 'LT', 'LTE', 'EQ', 'NE')
    ),
    CONSTRAINT ck_alert_severity CHECK (
        severity IN ('INFO', 'WARNING', 'CRITICAL')
    ),
    CONSTRAINT ck_alert_duration CHECK (duration_seconds >= 0)
);

CREATE TABLE incidents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    server_id UUID REFERENCES servers(id) ON DELETE SET NULL,
    alert_rule_id UUID REFERENCES alert_rules(id) ON DELETE SET NULL,
    fingerprint VARCHAR(255) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    severity VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    acknowledged_at TIMESTAMPTZ,
    acknowledged_by VARCHAR(150),
    resolved_at TIMESTAMPTZ,
    resolved_by VARCHAR(150),
    last_notified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_incident_severity CHECK (
        severity IN ('INFO', 'WARNING', 'CRITICAL')
    ),
    CONSTRAINT ck_incident_status CHECK (
        status IN ('OPEN', 'ACKNOWLEDGED', 'INVESTIGATING', 'RESOLVED')
    )
);

CREATE UNIQUE INDEX uq_active_incident_fingerprint
    ON incidents(fingerprint)
    WHERE status IN ('OPEN', 'ACKNOWLEDGED', 'INVESTIGATING');

CREATE INDEX idx_incidents_status_started
    ON incidents(status, started_at DESC);

CREATE INDEX idx_incidents_server_started
    ON incidents(server_id, started_at DESC);

CREATE TABLE incident_history (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    incident_id UUID NOT NULL REFERENCES incidents(id) ON DELETE CASCADE,
    action VARCHAR(50) NOT NULL,
    old_status VARCHAR(30),
    new_status VARCHAR(30),
    note TEXT,
    actor VARCHAR(150),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_incident_history_incident_time
    ON incident_history(incident_id, created_at DESC);

CREATE TABLE server_probes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    server_id UUID NOT NULL REFERENCES servers(id) ON DELETE CASCADE,
    probe_code VARCHAR(100) NOT NULL,
    probe_type VARCHAR(20) NOT NULL,
    target VARCHAR(500) NOT NULL,
    interval_seconds INTEGER NOT NULL DEFAULT 60,
    timeout_ms INTEGER NOT NULL DEFAULT 5000,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_server_probe UNIQUE(server_id, probe_code),
    CONSTRAINT ck_probe_type CHECK (probe_type IN ('HTTP', 'TCP'))
);

CREATE TABLE audit_logs (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor VARCHAR(150) NOT NULL,
    action VARCHAR(100) NOT NULL,
    resource_type VARCHAR(100) NOT NULL,
    resource_id VARCHAR(150),
    source_ip INET,
    details JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_logs_time ON audit_logs(created_at DESC);
CREATE INDEX idx_audit_logs_resource ON audit_logs(resource_type, resource_id);
~~~

## 7.3 Schema notes

-   `credential_reference` points to a secret manager or mounted secret;
    it is not the private key.
-   `collection_history` stores collection events, not every metric
    sample.
-   `failed_metric_families` records partial collection details.
-   `incidents.fingerprint` prevents duplicate active incidents.
-   Use transactions when changing incident status and inserting
    incident history.
-   Add a users/roles schema only if the platform does not integrate
    with an existing identity provider.
-   Consider partitioning or scheduled retention for
    `collection_history` and `audit_logs` as volume grows.
-   Do not store Prometheus time-series samples in PostgreSQL.
-   Use Flyway migrations for all schema changes.

## 7.4 Standard release migrations

Use a new Flyway migration after the baseline above. The schema excerpt below covers the configuration and lifecycle changes. Keep existing applied migrations immutable.

~~~sql
ALTER TABLE servers DROP CONSTRAINT ck_servers_status;
ALTER TABLE servers ADD CONSTRAINT ck_servers_status CHECK (
    status IN ('UNKNOWN','HEALTHY','WARNING','CRITICAL','UNREACHABLE',
               'DEGRADED','DISABLED')
);
ALTER TABLE servers
    ADD COLUMN monitoring_enabled_at TIMESTAMPTZ,
    ADD COLUMN owner_team TEXT,
    ADD COLUMN tags JSONB NOT NULL DEFAULT '{}',
    ADD COLUMN inventory JSONB NOT NULL DEFAULT '{}',
    ADD COLUMN check_overrides JSONB NOT NULL DEFAULT '{}';
UPDATE servers SET monitoring_enabled_at = COALESCE(last_success_at, created_at)
WHERE enabled;

CREATE TABLE monitoring_templates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code TEXT NOT NULL,
    revision INTEGER NOT NULL CHECK (revision > 0),
    parent_id UUID REFERENCES monitoring_templates(id),
    checks JSONB NOT NULL,
    UNIQUE (code, revision)
);
ALTER TABLE servers ADD COLUMN template_id UUID REFERENCES monitoring_templates(id);

ALTER TABLE server_probes DROP CONSTRAINT ck_probe_type;
ALTER TABLE server_probes ADD CONSTRAINT ck_probe_type
    CHECK (probe_type IN ('HTTP','HTTPS','TCP','DNS','TLS','ICMP'));
ALTER TABLE server_probes ADD COLUMN expectations JSONB NOT NULL DEFAULT '{}';

CREATE TABLE maintenance_windows (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    server_id UUID REFERENCES servers(id),
    group_id UUID REFERENCES server_groups(id),
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    reason TEXT NOT NULL,
    created_by TEXT NOT NULL,
    cancelled_at TIMESTAMPTZ,
    CHECK (num_nonnulls(server_id, group_id) = 1),
    CHECK (ends_at > starts_at)
);
CREATE INDEX ix_maintenance_time ON maintenance_windows(starts_at, ends_at);

ALTER TABLE incidents
    ADD COLUMN assigned_to TEXT,
    ADD COLUMN root_cause TEXT,
    ADD COLUMN resolution_note TEXT,
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

CREATE TABLE notification_outbox (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    incident_id UUID NOT NULL REFERENCES incidents(id),
    event_key TEXT NOT NULL UNIQUE,
    channel TEXT NOT NULL,
    state TEXT NOT NULL DEFAULT 'PENDING',
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    delivered_at TIMESTAMPTZ,
    last_error_code TEXT
);
CREATE INDEX ix_outbox_due ON notification_outbox(next_attempt_at)
    WHERE state = 'PENDING';
~~~

Derive maintenance at query time to preserve underlying server health. Retain historical group membership or record which servers each window covered. Use separate follow-up migrations for scoped silences, rule deployment revisions, delivery attempts, and check state transitions. Store each transition with source, event ID, server or probe ID, state and UTC time. Use those events to reconstruct availability across restarts. Keep samples in Prometheus. Decommission with a soft delete while dependent history is retained.

---

# 8. Prometheus Integration

## 8.1 Data path

1.  Spring Boot maintains the latest successfully collected values.
2.  Micrometer gauges expose those values.
3.  Prometheus scrapes `/actuator/prometheus`.
4.  Prometheus stores samples in its TSDB.
5.  Grafana queries Prometheus.
6.  Prometheus evaluates alert rules.
7.  Alertmanager routes alerts to the Spring Boot webhook or another
    configured receiver.
8.  Spring Boot deduplicates incidents and sends Telegram notifications.

## 8.2 Application configuration

Example `application.yml`:

~~~yaml
server:
  port: 8080
  shutdown: graceful

spring:
  application:
    name: monitoring-api
  datasource:
    url: ${DB_URL:jdbc:postgresql://postgres:5432/monitoring_db}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
  flyway:
    enabled: true

monitoring:
  collection:
    interval-ms: 60000
    initial-delay-ms: 10000
    max-concurrent: 10
    queue-capacity: 100
    overall-deadline-ms: 30000
  ssh:
    known-hosts: ${SSH_KNOWN_HOSTS:/etc/monitoring/ssh/known_hosts}
    connect-timeout-ms: 5000
    command-timeout-ms: 10000
    private-key-path: ${SSH_PRIVATE_KEY_PATH:/run/secrets/monitoring_ssh_key}

management:
  endpoints:
    web:
      exposure:
        include: health,prometheus
  endpoint:
    health:
      probes:
        enabled: true
  prometheus:
    metrics:
      export:
        enabled: true
~~~

Do not commit real credentials or private key contents into this file.

## 8.3 Prometheus configuration

`infrastructure/prometheus/prometheus.yml`:

~~~yaml
global:
  scrape_interval: 15s
  evaluation_interval: 15s
  scrape_timeout: 10s

scrape_configs:
  - job_name: monitoring-api
    metrics_path: /actuator/prometheus
    static_configs:
      - targets:
          - monitoring-api:8080

rule_files:
  - /etc/prometheus/rules/*.yml

alerting:
  alertmanagers:
    - static_configs:
        - targets:
            - alertmanager:9093
~~~

## 8.4 Metric naming

Use stable metric names and low-cardinality labels.

| Measurement | Example exported series |
| --- | --- |
| CPU, load and uptime | `monitored_server_cpu_usage_ratio`, `monitored_server_cpu_core_usage_ratio`, `monitored_server_load1`, `monitored_server_load5`, `monitored_server_load15`, `monitored_server_uptime_seconds` |
| Memory | `monitored_server_memory_usage_ratio`, `monitored_server_memory_total_bytes`, `monitored_server_memory_available_bytes`, `monitored_server_swap_used_bytes` |
| Filesystems | `monitored_server_filesystem_usage_ratio`, `monitored_server_filesystem_size_bytes`, `monitored_server_filesystem_available_bytes`, `monitored_server_filesystem_inode_usage_ratio` |
| Disk | `monitored_server_disk_read_bytes_per_second`, `monitored_server_disk_write_bytes_per_second`, `monitored_server_disk_read_iops`, `monitored_server_disk_read_latency_seconds` |
| Network | `monitored_server_network_receive_bytes_per_second`, `monitored_server_network_transmit_bytes_per_second`, `monitored_server_network_receive_errors_total` |
| Processes and probes | `monitored_server_process_count`, `monitored_probe_success`, `monitored_probe_duration_seconds`, `monitored_probe_last_observation_timestamp_seconds`, `monitored_probe_consecutive_failures` |
| Collection health | `monitored_server_last_success_timestamp_seconds`, `monitored_server_collection_success`, `monitored_server_collection_duration_seconds`, `monitored_server_collection_failures_total`, `monitored_server_family_valid` |

Use `server_id`, `server_code`, `server_group` and `environment` consistently. Add `device`, `interface`, `mountpoint`, `core`, `family` or bounded `probe_id` only to relevant series. Keep one aggregate CPU series per server. Never use PID, process arguments, raw URLs, incident IDs or arbitrary tags as labels.

Avoid labels containing

- timestamps
- error messages
- request IDs
- arbitrary command output
- unbounded process names
- user-generated descriptions

Register gauges once and update their backing values. Do not register a
new gauge on every collection. Remove meters when a server/device is
permanently decommissioned. If multiple application replicas are
deployed, make sure every scrape target exposes a coherent fleet view or
use a dedicated shared metrics aggregation strategy.

## 8.5 Alert rules

The following values are starting points for a 60-second monitoring profile. Tune them by environment, role, network path and workload. A condition must persist for the stated time using fresh data. A single failed observation can change the detail view before a notification is due.

| Signal | Warning | Critical | Evaluation |
| --- | --- | --- | --- |
| CPU utilization | ≥80% | ≥95% | 5 min |
| Memory utilization | ≥80% | ≥90% | 5 min |
| Filesystem space or inodes | ≥80% | ≥90% | 5 min per mount |
| CPU iowait | ≥15% | ≥30% | 5 min |
| Packet loss when measurable | ≥5% | ≥15% | 3 min with a defined sample count |
| Network round trip | ≥100 ms | ≥300 ms | 3 min |
| HTTP response time | ≥1 s | ≥3 s | 5 min |
| TLS certificate remaining lifetime | ≤30 days | ≤7 days | On observation |
| Host reachability or service availability | 2 failed rounds | 3 failed rounds | Count completed checks, never scrapes |
| Age of core collection | ≥2 intervals | ≥5 intervals | From last core success or enablement |

For each enabled host expose `monitored_server_collection_reference_timestamp_seconds`, initialized from enablement until a core success, and `monitored_server_collection_interval_seconds`. Emit a validity gauge with a bounded `family` label, updated after each attempt. For a missing mount omit its current value independently of other mounts. Compute age at rule evaluation time so a stalled scheduler cannot keep a gauge fresh.

Example subset for `infrastructure/prometheus/rules/server-alerts.yml`

~~~yaml
groups:
  - name: server-health
    rules:
      - record: server:collection_age_intervals
        expr: |
          (time() - monitored_server_collection_reference_timestamp_seconds)
            / on(server_id) monitored_server_collection_interval_seconds
      - alert: ServerCollectionStale
        expr: server:collection_age_intervals >= 2
        labels:
          severity: warning
        annotations:
          summary: "Core collection is at least two intervals old"
      - alert: ServerCollectionStaleCritical
        expr: server:collection_age_intervals >= 5
        labels:
          severity: critical
        annotations:
          summary: "Core collection is at least five intervals old"
      - alert: ServerCpuHigh
        expr: |
          (monitored_server_cpu_usage_ratio >= 0.80)
            and on(server_id) (server:collection_age_intervals < 2)
            and on(server_id) (monitored_server_family_valid{family="cpu"} == 1)
        for: 5m
        labels:
          severity: warning
        annotations:
          summary: "CPU has remained at or above 80% for five minutes"
      - alert: ServerCpuCritical
        expr: |
          (monitored_server_cpu_usage_ratio >= 0.95)
            and on(server_id) (server:collection_age_intervals < 2)
            and on(server_id) (monitored_server_family_valid{family="cpu"} == 1)
        for: 5m
        labels:
          severity: critical
        annotations:
          summary: "CPU has remained at or above 95% for five minutes"
      - alert: MonitoringApiScrapeFailed
        expr: up{job="monitoring-api"} == 0
        for: 1m
        labels:
          severity: critical
        annotations:
          summary: "Prometheus cannot scrape the monitoring API"
~~~

Apply equivalent freshness, per-resource validity and duration guards to memory, filesystem, inode and other rules. Monitor SSH collection failures separately from reachability. Use probe timestamps for service checks. A missing scrape target needs a platform alert and an external watchdog. Never infer a fleet outage from one missing metrics endpoint.

## 8.6 Alert ownership and publication

Prometheus is the sole threshold evaluator. Spring Boot stores approved definitions in PostgreSQL. Generate rule files from typed templates, validate syntax and fixture outcomes, stage the change, then have the deployment process reload Prometheus. Record the active revision and show pending or failed publication in the portal. Keep the last working rules on failure.

Map warning and critical variants to a common condition key. Keep only the highest active severity for each affected resource and use a configurable healthy recovery interval to limit flapping. Alertmanager groups related alerts and sends firing and resolved events to the internal Spring Boot webhook. Spring Boot owns incident history and delivery. Configure an authenticated internal receiver and reject duplicate or out-of-order events.

---

# 9. Incident and Notification Flow

~~~mermaid
flowchart TD
    A["Validated webhook"] --> B{"Event current?"}
    B -->|No| C["Ignore duplicate or older event"]
    B -->|Yes| D{"Any severity active?"}
    D -->|Yes| E["Open or update one incident"]
    D -->|No| F{"Recovery confirmed?"}
    F -->|No| G["Keep open and flag missing evidence"]
    F -->|Yes| H["Resolve active incident"]
    E --> I["Record history and delivery decision"]
    H --> I
    I --> J{"Notifications allowed?"}
    J -->|Yes| K["Queue notification"]
    J -->|No| L["Record suppression reason"]
~~~

## 9.1 Fingerprint

Build a stable key from server ID, condition key and resource identity (mount, interface, device or probe ID). Use a platform identity for central failures. Exclude changing values, severity and time. Keep the individual alert instances so clearing the warning cannot resolve an active critical incident. Apply the active-incident unique index and retry a concurrent insert as an update.

## 9.2 Incident lifecycle

-   `OPEN`: New active incident.
-   `ACKNOWLEDGED`: An operator has accepted ownership.
-   `INVESTIGATING`: Work is in progress.
-   `RESOLVED`: Alert condition has cleared or an authorized operator
    has resolved it.

Every transition should write an `incident_history` record with actor,
timestamp, previous status, new status, and optional note.

## 9.3 Telegram notification

Include

- Severity
- Server name/code
- Environment
- Alert title
- Observed value and threshold
- Mount point/device/interface if relevant
- First-seen time
- Link to internal incident/dashboard

Add notification deduplication and rate limiting. Avoid sending a
Telegram message every 15-second Prometheus evaluation. Notify on
incident creation, escalation, and resolution, with optional controlled
reminders.

## 9.4 Ownership, escalation and delivery

Record affected resource, observed value, threshold, first detection, owner, acknowledgement, timeline, resolution time, cause and notes. An operator can acknowledge, assign or investigate. Recovery can close any active state. A resolved alert caused by expired data requires fresh recovery evidence before sending an all-clear. Record a reason for manual resolution and surface a still-firing condition again.

Update incident, history and notification outbox in one transaction. Deduplicate by incident ID, transition sequence, channel and destination. Workers retry transient failures with a limit, record attempt times and results, and surface exhausted attempts in platform health. A delivery timeout may leave the external result unknown. Reconcile before retrying where possible.

Show incidents in the in-app inbox immediately. Send Telegram on opening, severity escalation and confirmed recovery. If a critical incident is unacknowledged after the configured delay, notify the next responsible contact once per escalation step. Acknowledgement stops reminders while preserving the incident and recovery notice.

## 9.5 Maintenance and silences

A maintenance window covers a server or group for `[start, end)`. Require an owner, reason, scope and end time. Show local time and zone in the portal, persist UTC and audit creation, edits and cancellation. Continue checking hosts, calculating underlying health and recording transitions. Suppress affected deliveries at dispatch time, including retries. Keep the Alertmanager webhook flowing.

A silence only mutes matching notifications. It never changes downtime accounting. Merge overlapping maintenance intervals and re-evaluate current incidents when the last window ends. Send one notification for each continuing problem, skip already recovered problems and avoid recovery messages for incidents never announced. Suppress no unrelated server or platform alerts.

---

# 10. Application and Service Availability Checks

Define required services for each server role. Run endpoint probes centrally through a bounded Spring Boot worker pool. The optional central Blackbox Exporter can replace equivalent endpoint checks later. Assign each probe to one executor. No remote exporter is required.

| Check | Success criteria | Record |
| --- | --- | --- |
| HTTP or HTTPS | Expected status and optional bounded content match. Validate TLS for HTTPS. | Duration, status, match result and error class |
| TCP | An approved listener accepts a connection within its deadline. | Connection time and result |
| DNS | Approved resolver returns the expected record or permitted answer set. | Query duration and result |
| TLS | Certificate chain, hostname and validity match the configured endpoint. | Expiry, remaining lifetime and verification result |
| ICMP when permitted | Replies arrive within the configured round. | Sent and received counts, loss and round-trip time |
| Systemd | Approved local unit has the expected state. | Unit state and observation time through SSH |
| Required process | Approved executable is present in a complete visible snapshot. | Matched count and snapshot coverage |

Use a 60-second default probe interval and a 5-second deadline shorter than the interval. Classify results as `UP`, `DOWN` or `UNKNOWN`. An unsupported check, missed run, incomplete process list or broken probe worker produces unknown evidence. Keep consecutive failure counts per check. Use a designated independent reachability check for host status and report blocked ICMP as unavailable where the network disallows it.

At onboarding validate permitted destinations, ports, URL schemes and resolved addresses against the approved VPN inventory. Recheck the actual connection address and disable redirects by default. Limit response size and time, use safe read-only endpoints and discard response bodies. Never expose arbitrary shell input or unrestricted probe targets. Record probe ID, source, timestamp, duration and a bounded outcome code.

**Example.** A successful connection to the database port shows that the listener answers. A slow application can still be in warning. When the SSH key fails but the application answers, show degraded collection and retain the independent availability result.

---

# 11. Angular Frontend Specification

## 11.1 Main navigation

| Area | Pages |
| --- | --- |
| Dashboard | Fleet overview and fullscreen operations view |
| Infrastructure | Servers, inventory, groups and templates |
| Monitoring | Resources, processes, services, interfaces and endpoint checks |
| Operations | Incidents, timeline, rules, silences, maintenance and delivery history |
| Analytics | Historical comparison, availability, usage and incident reports |
| Administration | Users, roles, credentials, audit, settings and platform health |

## 11.2 Dashboard overview

Show counts for every primary state in section 4.12. They must sum to the filtered inventory. Keep incident count separate. Provide a health map with text labels, affected-server links, environment and group filters, top CPU and memory consumers, fullest mounts, network traffic and recent failures. A tile opens the matching filtered list. Preserve filters and time range on return.

Display freshness and the number of included hosts beside each aggregate. Use an unweighted average of fresh per-host CPU ratios, memory used divided by total memory across the same eligible hosts, highest selected mount utilization and summed throughput of non-overlapping interfaces. Show unavailable when the denominator is zero.

Use one authenticated SSE stream per session for state changes. Load a snapshot first, coalesce bursts, re-fetch authorized state on reconnect and fall back to bounded polling. Display the last observed measurement and connection state separately. A heartbeat only confirms stream connectivity.

## 11.3 Server inventory

Search by name, code, environment, group, owner, location and tags. Paginate and sort on the server. Include permitted VPN address, status, SSH result, last success, sample age, CPU, RAM and fullest mount. Support registration, connection testing, enabling, disabling and audited decommissioning.

### Monitoring templates

| Template | Checks added |
| --- | --- |
| Linux Standard | Core resources, boot ID, uptime, identity, process snapshot and collection quality |
| Web Server | Linux Standard plus web unit state, HTTPS, DNS and certificate expiry |
| Application Server | Linux Standard plus required process, health endpoint and latency |
| Database Server | Linux Standard plus configured unit and TCP listener |
| Storage Server | Linux Standard plus selected mounts, inodes, device latency and read-only state |
| Critical Production | A chosen base profile with tighter service intervals and escalation settings |

Assign one versioned template per server. Resolve global defaults, parent templates, selected revision and explicit server overrides in that order. Reject cycles, unknown checks, duplicate identities and invalid durations. Show the effective configuration and unsupported checks before activation. A new template revision requires an explicit rollout with a preview, audit entry and rollback option.

**Onboarding example.** Register a web server, verify its SSH host key, test access, then select Web Server. Confirm the expected HTTPS response and authorized DNS resolver. Preview inherited CPU limits and a server-specific mount override. Enable collection, verify a first snapshot and wait for a second sample before interpreting rates.

## 11.4 Server detail page

Provide Overview, CPU, Memory, Storage, Network, Processes, Services, Collection History, Incidents and Configuration tabs. Include OS, kernel, architecture, capacity, last reboot, uptime, timezone and owner. Link an incident to its affected resource and original time window.

Offer 15 minutes, 30 minutes, 1, 6, 12 and 24 hours, 7 and 30 days, and custom ranges within retention. Include refresh, zoom, tooltips with units, minimum, maximum, average, applicable percentiles, thresholds, incident markers, CSV and fullscreen. Compare the same metric on multiple hosts or against a previous period. Label downsampling and preserve gaps. Use bounded backend queries or authorized Grafana links. Keep Prometheus private.

## 11.5 UX states

Every metric widget must support

- Loading
- No data
- Fresh data
- Stale data
- Collection failed
- Partial data
- Server disabled

Do not show `0` for missing metrics. Use an explicit unavailable/stale
state.

## 11.6 Reports and time accounting

Support on-demand reports for a selected time range, server, environment or group. Include the time zone, generation time, applied filters and observation coverage in the CSV and portal. Restrict exports to permitted fields and neutralize spreadsheet formulas in user-entered text. Scheduled email, PDF and Excel workbooks are later options.

| Report | Measures |
| --- | --- |
| Infrastructure health | State counts, open incidents, collection success and latest failures |
| Availability and downtime | Observed up and down time, unknown duration, maintenance exclusions, outage count and coverage |
| Resource use | Average and peak CPU, memory, disk and network usage with highest consumers |
| Incident response | Opened, resolved and outstanding cases, acknowledgement time, resolution time and repeat offenders |

Calculate availability per explicitly selected probe or host reachability policy. Split intervals at state changes, freshness expiry, disablement and maintenance boundaries. Clip to the requested period and subtract the union of planned maintenance once. Exclude disabled periods. Unknown time includes unavailable history, gaps and unobserved time before the first sample.

~~~text
eligible = up + down + unknown
observed_availability_percent = 100 * up / (up + down)
coverage_percent = 100 * (up + down) / eligible
~~~

Show **N/A** for a zero denominator. For example, a 60-minute window containing 10 minutes of maintenance, 42 up, 3 down and 5 unknown yields 93.33% observed availability and 90% coverage. Show both figures together. This operational measure does not establish contractual SLA compliance.

Measure acknowledgement and resolution from incident opening. Report means, included case counts and outstanding cases separately. Calculate detection delay only when an independent event start time exists. Aggregate distinct observations to avoid overweighting repeated scrapes.

---

# 12. Grafana Dashboard Specification

Create provisioned dashboards for:

1.  Fleet overview
2.  Per-server overview
3.  CPU and load
4.  Memory
5.  Filesystem usage
6.  Network throughput
7.  Disk I/O
8.  Collection health
9.  Service latency, certificate lifetime and probe coverage
10. Collector saturation and delivery backlog

Use the `server_id`, `environment` and `server_group` variables.

Provide a clear link from an Angular server detail page to the
corresponding Grafana dashboard, preserving the selected server
variable.

---

# 13. Docker Compose Deployment

## 13.1 Deployment principles

-   Pin every image to a tested version or immutable digest.
-   Use persistent volumes for PostgreSQL, Prometheus, Alertmanager and Grafana.
-   Keep internal services on private Docker networks.
-   Publish only Nginx HTTPS.
-   Mount SSH private key and known-hosts file read-only.
-   Run containers as non-root where supported.
-   Add health checks and restart policies.
-   Set resource limits based on load tests.
-   Keep secrets outside the Compose file.
-   Back up PostgreSQL and Prometheus data according to separate
    retention requirements.

## 13.2 Compose baseline

This is a deployment template. Replace image versions, domains, secrets,
health checks, and resource settings with values tested in your
environment.

~~~yaml
services:
  nginx:
    image: nginx:1.27-alpine
    container_name: monitoring-nginx
    ports:
      - "443:443"
    volumes:
      - ./nginx/conf.d:/etc/nginx/conf.d:ro
      - ./nginx/certs:/etc/nginx/certs:ro
    depends_on:
      - monitoring-frontend
      - monitoring-api
    restart: unless-stopped
    networks:
      - frontend
      - backend

  monitoring-frontend:
    image: registry.example.internal/monitoring-frontend:1.0.0
    container_name: monitoring-frontend
    restart: unless-stopped
    networks:
      - frontend

  monitoring-api:
    image: registry.example.internal/monitoring-api:1.0.0
    container_name: monitoring-api
    environment:
      DB_URL: jdbc:postgresql://postgres:5432/monitoring_db
      DB_USERNAME: ${DB_USERNAME}
      DB_PASSWORD: ${DB_PASSWORD}
      SSH_PRIVATE_KEY_PATH: /run/secrets/monitoring_ssh_key
      SSH_KNOWN_HOSTS: /etc/monitoring/ssh/known_hosts
      TELEGRAM_BOT_TOKEN: ${TELEGRAM_BOT_TOKEN}
      TELEGRAM_CHAT_ID: ${TELEGRAM_CHAT_ID}
    volumes:
      - ./ssh/known_hosts:/etc/monitoring/ssh/known_hosts:ro
      - ./ssh/monitoring_ed25519:/run/secrets/monitoring_ssh_key:ro
    depends_on:
      postgres:
        condition: service_healthy
    restart: unless-stopped
    networks:
      - backend
      - monitoring-vpn

  postgres:
    image: postgres:16
    container_name: monitoring-postgres
    environment:
      POSTGRES_DB: monitoring_db
      POSTGRES_USER: ${DB_USERNAME}
      POSTGRES_PASSWORD: ${DB_PASSWORD}
    volumes:
      - postgres_data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${DB_USERNAME} -d monitoring_db"]
      interval: 10s
      timeout: 5s
      retries: 5
    restart: unless-stopped
    networks:
      - backend

  prometheus:
    image: prom/prometheus:v2.55.1
    container_name: monitoring-prometheus
    command:
      - "--config.file=/etc/prometheus/prometheus.yml"
      - "--storage.tsdb.path=/prometheus"
      - "--storage.tsdb.retention.time=30d"
    volumes:
      - ./prometheus/prometheus.yml:/etc/prometheus/prometheus.yml:ro
      - ./prometheus/rules:/etc/prometheus/rules:ro
      - prometheus_data:/prometheus
    restart: unless-stopped
    networks:
      - backend

  alertmanager:
    image: prom/alertmanager:v0.27.0
    container_name: monitoring-alertmanager
    volumes:
      - ./alertmanager/alertmanager.yml:/etc/alertmanager/alertmanager.yml:ro
      - alertmanager_data:/alertmanager
    command:
      - "--config.file=/etc/alertmanager/alertmanager.yml"
      - "--storage.path=/alertmanager"
    restart: unless-stopped
    networks:
      - backend

  grafana:
    image: grafana/grafana:11.3.0
    container_name: monitoring-grafana
    environment:
      GF_SECURITY_ADMIN_USER: ${GRAFANA_ADMIN_USER}
      GF_SECURITY_ADMIN_PASSWORD: ${GRAFANA_ADMIN_PASSWORD}
      GF_SERVER_ROOT_URL: https://monitoring.example.internal/grafana/
      GF_SERVER_SERVE_FROM_SUB_PATH: "true"
    volumes:
      - grafana_data:/var/lib/grafana
      - ./grafana/provisioning:/etc/grafana/provisioning:ro
    restart: unless-stopped
    networks:
      - backend

volumes:
  postgres_data:
  prometheus_data:
  grafana_data:
  alertmanager_data:

networks:
  frontend:
  backend:
    internal: true
  monitoring-vpn:
    # Configure routing so this network/container can reach the VPN subnets.
    # A Docker network declaration alone does not create VPN routes.
~~~

**Production note:** The image versions above are illustrative pins, not
a statement that they are the newest or currently supported versions.
Verify supported releases, compatibility, and security advisories before
deployment, then lock tested versions or digests.

## 13.3 VPN routing validation

Before enabling production collection

- Confirm the central host can reach each remote VPN address.
- Confirm the collector container can reach each remote VPN address.
- Confirm routing in both directions.
- Confirm VPN firewall rules permit SSH only from the collector source.
- Confirm DNS resolution if hostnames are used.
- Confirm the container's return route uses the correct interface.
- Test a real SSH handshake from inside the collector container.

If container routing cannot be safely configured, evaluate host
networking for the collector service with a documented security review.
Do not assume host networking is automatically the best choice.

## 13.4 Nginx reverse proxy

Configure

- HTTPS only.
- HTTP-to-HTTPS redirect.
- Strong TLS configuration.
- Request size limits.
- Security headers.
- Proxy routes for `/api/` and frontend assets.
- Optional `/grafana/` route restricted to authorized internal users.
- No public route to PostgreSQL, Prometheus, Alertmanager, or actuator endpoints.

For `/api/v1/events`, disable response buffering and set the proxy read timeout longer than the heartbeat interval. Test reconnects and scoped authorization through Nginx. The Compose example shows one key for a test environment. Resolve each host's approved credential reference through the configured secret provider before multi-key rollout. Permit only required traffic to approved service targets and resolvers.

---

# 14. Capacity and Retention

For an initial fleet of approximately 5–50 Linux servers, a reasonable
central-host starting point is:

| Resource | Starting point |
| --- | --- |
| CPU | 8 vCPU |
| RAM | 16 GB |
| Storage | 300 GB SSD |
| Collection interval | 60 seconds |
| Prometheus retention | 30 days |
| PostgreSQL backups | Daily, with tested restore |
| Concurrent SSH workers | 5–10 |

These are planning estimates, not guaranteed sizing. Actual resource
usage depends on metric cardinality, scrape configuration, dashboard
queries, retention, number of interfaces/mounts, and concurrent users.
Benchmark before committing production capacity.

Prometheus storage planning should be based on measured active time
series and sample ingestion rate. Avoid high-cardinality labels.

Retention recommendations

- Prometheus: begin with 30 days; adjust after measuring disk growth.
- Collection history: retain 90 days initially, subject to operational requirements.
- Audit logs: retain according to company policy.
- Incident records: retain according to operational/compliance requirements.
- Backups: encrypt, isolate, and regularly test restores.

---

# 15. Observability of the Monitoring Platform

The monitoring platform itself must be monitored.

Track

- API health and readiness
- Scheduler last-run timestamp
- Number of enabled servers
- Number of queued collection tasks
- Active SSH workers
- Collection duration percentiles
- Collection success/failure rate
- Prometheus scrape health
- PostgreSQL connection pool
- Disk usage of Prometheus and PostgreSQL volumes
- Telegram delivery failures
- Alertmanager webhook failures

Add an independent external check for the central monitoring host. A
monitoring system cannot reliably report its own total outage.

## 15.1 Platform health dashboard

Show queue depth, oldest pending task, skipped runs, active workers, scheduler lag, P50/P95 collection duration, fresh hosts by group, errors by category and notification backlog age. Include last successful backup, last tested restore, API availability, scrape health, database, Grafana and Alertmanager status. Link each failure to its runbook.

Measure separately at 5, 25 and 50 hosts. Initial engineering goals under normal conditions are P95 queue lag below 5 seconds, P95 core collection below 10 seconds, ordinary dashboard API P95 below 500 ms and Telegram first attempt within 30 seconds of an eligible webhook. Record achieved values and failures with the workload. These are proposed targets pending measurement.

For 50 hosts at 60-second intervals, ten workers averaging 5 seconds per host consume about 42% of worker time. At a 30-second timeout the same fleet demands 250%. Test this scenario and verify bounded admission, visible skipped work, independent probes and automatic recovery. At one recorded event per minute, 50 hosts produce 6.48 million collection records in 90 days before retries. Automate retention and measure index and storage growth.

---

# 16. Backup and Recovery

## 16.1 PostgreSQL

-   Perform daily logical or physical backups according to database size
    and recovery objectives.
-   Encrypt backup files.
-   Store backups outside the monitoring host.
-   Test restore procedures regularly.
-   Include Flyway migration state and application configuration in
    recovery planning.

Example logical backup:

~~~bash
pg_dump -Fc -h <postgres-host> -U <db-user> -d monitoring_db \
  -f monitoring_db_$(date +%F).dump
~~~

Example restore into a prepared database:

~~~bash
pg_restore -h <postgres-host> -U <db-user> \
  -d monitoring_db --clean --if-exists monitoring_db_YYYY-MM-DD.dump
~~~

Review `--clean` carefully before restoring to a live environment.

## 16.2 Prometheus

-   Persist `/prometheus` on durable storage.
-   Use Prometheus snapshots or a tested backup approach.
-   Do not copy a live TSDB directory using an unsafe filesystem copy.
-   If historical metrics can be regenerated only prospectively,
    document the accepted data-loss window.

## 16.3 Grafana

-   Provision dashboards and data sources as code.
-   Back up the Grafana volume if users create dashboards through the
    UI.
-   Prefer version-controlled dashboard JSON for repeatable deployments.

## 16.4 Recovery order

1.  Restore VPN connectivity and routing.
2.  Restore PostgreSQL.
3.  Deploy Spring Boot API and verify Flyway/schema.
4.  Restore Prometheus data/configuration.
5.  Restore Grafana configuration/data.
6.  Verify Alertmanager routing.
7.  Verify SSH access to a test remote server.
8.  Run manual collection.
9.  Confirm dashboard freshness and alert delivery.

---

# 17. Implementation Roadmap

| Phase | Deliverables | Acceptance gate |
| --- | --- | --- |
| 0 · Foundation | VPN, network restrictions, dedicated account, host verification, secret references and roles | One approved host passes onboarding. An unknown key fails and a viewer cannot change configuration. |
| 1 · Collector | Batched SSH, parsers, baseline reset, process visibility, service states and bounded scheduling | A 60-second profile produces valid deltas after two samples. Reboot, timeout and partial data are distinguishable. |
| 2 · Inventory | Flyway, server groups, templates, overrides, lifecycle, audit and history | An operator can preview and roll back a template rollout. Configuration survives restart. |
| 3 · Checks and metrics | Independent probes, observations, stable gauges, freshness, rule validation and publication | HTTP, TCP, DNS and TLS fixtures pass. SSH failure cannot fabricate an application outage. |
| 4 · Operations | Alertmanager webhook, incidents, maintenance, silences, outbox, Telegram and in-app notifications | One incident survives severity changes. Maintenance suppresses delivery without losing evidence. |
| 5 · Portal and reports | Angular dashboard, SSE, history, comparison, CSV, Grafana and platform health | Reconnecting clients see correct scope. A report reconciles with known gaps and planned downtime. |
| 6 · Production readiness | Backups, restoration, dependency checks, load tests, resource limits and independent watchdog | Run the section 18 scenarios, complete section 20 and record owners for outstanding operational risks. |

Start with one representative Linux host, expand to a small group with different roles, then test the full target fleet. Keep advanced features outside the release gate.

---

# 18. Testing Strategy

## 18.1 Unit tests

Test

- `/proc/stat` parser
- `/proc/meminfo` parser
- `/proc/net/dev` parser
- `/proc/diskstats` parser
- Filesystem parser with spaces and unusual mount names
- CPU delta calculations
- Network/disk rate calculations
- Counter reset/reboot behavior
- Missing and malformed command output
- Incident fingerprint generation

Use fixture files captured from representative Linux hosts. Remove
sensitive data before committing fixtures.

## 18.2 Integration tests

Test

- PostgreSQL migrations with Testcontainers
- Server CRUD
- SSH authentication success/failure
- Host-key mismatch rejection
- Command timeout and cancellation
- Partial collection behavior
- Prometheus metric registration/update
- Alertmanager webhook parsing
- Incident deduplication
- Telegram client failure/retry policy

## 18.3 Failure and load tests

Simulate

- Remote host offline
- VPN disconnected
- SSH daemon stopped
- Invalid key
- Changed host key
- Slow command
- Malformed output
- Server reboot/counter reset
- Full worker queue
- PostgreSQL unavailable
- Prometheus unavailable
- Telegram API unavailable
- Spring Boot restart during collection

Verify that

- One failed host does not block the fleet.
- Collection tasks remain bounded.
- No stale values are presented as fresh.
- The next successful sample recovers automatically.
- Notifications are deduplicated.

## 18.4 Standard release acceptance scenarios

| Scenario | Required result |
| --- | --- |
| A new host has never returned data | Unknown from enablement, warning at two intervals and critical collection alert at five. |
| SSH authentication fails while HTTPS succeeds | Degraded collection, service up, no inferred host outage. |
| SSH succeeds but the required API fails three rounds | Service incident becomes critical. Host reachability remains separate. |
| A mount vanishes while CPU remains available | Missing mount flagged, CPU history continues and no stale disk value triggers a fresh warning. |
| CPU moves from warning to critical, then readings disappear | One incident. No recovery message until fresh evidence or a documented manual resolution. |
| PID is reused or a process disappears | No invalid CPU spike or leaked command arguments. Restricted visibility is explicit. |
| One probe fails while the cache is scraped four times | Failure count increases once. |
| Two windows overlap and a silence extends beyond them | Count the union of maintenance once. Only silence delivery during the remaining muted period. |
| A 60-minute report has 10 planned, 42 up, 3 down and 5 unknown minutes | Availability 93.33%, coverage 90%. All-unknown windows show N/A for availability. |
| Two users subscribe to different groups | Neither sees the other group's events, exports or process details. Revocation ends access. |
| Rule publication fails or an alert webhook is repeated | Last working rules remain active. Repeated delivery creates no second active incident or queued event. |
| Entire VPN fails under a 50-host workload | Queue remains bounded, skipped work is visible, the portal stays usable and collection resumes after recovery. |
| Central host stops | An external watchdog alerts through an independent path. |

---

# 19. Operational Runbooks

## 19.1 Server shows unreachable

1.  Check the server's VPN connectivity.
2.  Check the central host route to the server VPN IP.
3.  Test connectivity from inside the collector container.
4.  Verify SSH port and firewall rules.
5.  Verify SSH daemon status on the remote server.
6.  Verify the monitoring public key is installed.
7.  Verify known-hosts entry and host-key fingerprint.
8.  Run the server connection test from the portal.
9.  Inspect collection history and structured error code.

Do not disable host-key verification as a troubleshooting shortcut.

## 19.2 Metrics are stale but SSH is reachable

1.  Check command exit status and stderr.
2.  Check whether a required Linux utility is missing.
3.  Check parser compatibility with the host distribution.
4.  Check worker queue saturation.
5.  Check per-server lock/lease state.
6.  Check collection timeout configuration.
7.  Check application logs for parser errors.

## 19.3 CPU/network metrics show spikes or negative values

1.  Confirm counter baselines belong to the same server boot.
2.  Confirm elapsed time is positive and measured correctly.
3.  Check counter reset/reboot handling.
4.  Check whether interfaces/devices are being double counted.
5.  Confirm the correct `/proc` fields are parsed.
6.  Confirm rate units are consistent.

## 19.4 Telegram notifications are duplicated

1.  Check Alertmanager grouping and repeat interval.
2.  Check stable incident fingerprint generation.
3.  Check the active-incident unique index.
4.  Check webhook retry/idempotency handling.
5.  Ensure only one alert evaluation system owns the rule.

---

# 20. Production Readiness Checklist

## Network and remote access

-   [ ] VPN routes work from the collector container.
-   [ ] Remote SSH is not publicly exposed.
-   [ ] Firewall allows only the central VPN source.
-   [ ] SSH public-key authentication is enabled.
-   [ ] Host-key verification is enforced.
-   [ ] Monitoring account has least privilege.
-   [ ] Private keys are stored outside source control and PostgreSQL.

## Collector

-   [ ] Fixed command allowlist is implemented.
-   [ ] Connection and command deadlines are enforced.
-   [ ] Output size is bounded.
-   [ ] Worker pool and queue are bounded.
-   [ ] Per-server concurrent collection is prevented.
-   [ ] Counter baselines reset on reboot/restart.
-   [ ] Rates use actual elapsed time.
-   [ ] Partial and failed collection are distinguishable.
-   [ ] Stale metrics are visibly marked.

## Data and metrics

-   [ ] PostgreSQL migrations are versioned.
-   [ ] PostgreSQL stores metadata, not metric samples.
-   [ ] Prometheus retention and disk sizing are configured.
-   [ ] Metric labels have bounded cardinality.
-   [ ] Gauge registration is stable.
-   [ ] Prometheus scrape succeeds.
-   [ ] Alert rules are tested.

## Application

-   [ ] Authentication and RBAC are enabled.
-   [ ] Administrative actions are audited.
-   [ ] API validation and error responses are consistent.
-   [ ] Actuator endpoints are private.
-   [ ] Angular handles loading, stale, partial, and no-data states.
-   [ ] Grafana access is restricted.

## Operations

-   [ ] PostgreSQL backup is automated.
-   [ ] Restore has been tested.
-   [ ] Prometheus data recovery is documented.
-   [ ] Container images are pinned and scanned.
-   [ ] Resource limits are configured.
-   [ ] Monitoring platform is independently monitored.
-   [ ] Runbooks are available to operators.

## Standard monitoring workflows

- [ ] Template inheritance, capability checks, preview and rollback work on representative hosts.
- [ ] Resource, process and service checks run with the dedicated account and report missing capabilities.
- [ ] SSH, host reachability and application status are independently verified.
- [ ] Warning, critical, stale, never-collected, disabled and maintenance states pass fixture tests.
- [ ] Overlapping maintenance and silences preserve incident history and report exclusions.
- [ ] Escalation, delivery retries, acknowledgement and recovery are tested end to end.
- [ ] Live reconnection, cross-group isolation and CSV access are verified.
- [ ] Dashboard totals reconcile with inventory and the sample availability calculation.
- [ ] Normal and overload measurements, restore evidence and watchdog results are recorded.

---

# 21. Final Implementation Decisions

Use the following decisions as the initial implementation baseline:

| Area | Decision |
| --- | --- |
| Remote monitoring | Agentless SSH and independent endpoint checks |
| Remote software installation | None |
| Network | Private VPN |
| Authentication | SSH public key |
| Host verification | Strict known-hosts |
| Collection interval | 60 seconds |
| Central backend | Spring Boot modular monolith |
| Frontend | Angular + Tailwind |
| Metadata database | PostgreSQL |
| Historical metrics | Prometheus |
| Dashboards | Grafana |
| Alert evaluation | Prometheus rules |
| Alert routing | Alertmanager webhook |
| Incident lifecycle | Spring Boot + PostgreSQL |
| Notifications | In-app and Telegram |
| Deployment | Docker Compose |
| Reverse proxy | Nginx + HTTPS |
| Remote privilege | Dedicated least-privilege account |
| Time-series persistence | Prometheus, not PostgreSQL |
| Remote logs | Out of scope for initial release |

## Recommended build order

Follow the phase gates in section 17. Keep a single source of truth for each rule, store operational metadata in PostgreSQL and retain numerical history in Prometheus. Verify the complete path from host observation through alert delivery and recovery before adding more hosts.

**Definition of done.** An operator can register a Linux server, verify SSH, apply a template and inspect fresh resource, process and service data without installing remote software. They can distinguish a service outage from lost visibility, investigate a chart, manage an incident, schedule maintenance and export a report showing both availability and coverage. Administrators can trace changes, recover the platform and detect a central outage independently. The release is ready for rollout once the acceptance scenarios and checklist have documented results.
```
