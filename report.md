# Telecom Bridge report

**Version:** `1.0.0-SNAPSHOT`  
**Date:** 2026-06-12

## Code coverage

Command: `mvn clean verify -Pcoverage`  
JaCoCo gates: ≥70% instructions, ≥60% branches (passed).


| Scope                                                     | Instructions | Branches | Lines |
| --------------------------------------------------------- | ------------ | -------- | ----- |
| Gateway aggregate (domain + infrastructure via app tests) | 85.8%        | 63.0%    | 86.7% |
| `telecom-bridge-application`                              | 89.7%        | 70.0%    | 91.0% |
| `telecom-bridge-domain`                                   | 85.0%        | 61.5%    | 86.8% |
| `telecom-bridge-infrastructure`                           | 86.2%        | 64.0%    | 86.7% |


HTML report: [docs/coverage-report/index.html](docs/coverage-report/index.html)

## Container security scan

Image: `telecom-bridge-gateway:latest`  
Scanner: Trivy (vuln only)  
Raw JSON: [docs/security/trivy-gateway.json](docs/security/trivy-gateway.json)


| Target                                                  | HIGH   | CRITICAL |
| ------------------------------------------------------- | ------ | -------- |
| Alpine 3.23.4 base (`libcrypto3`, `libssl3`, `openssl`) | 3      | 0        |
| `app.jar` (mostly Netty 4.1.114.Final)                  | 25     | 0        |
| **Total**                                               | **28** | **0**    |


## Load test — incremental ramp

Run ID: `run-20260612-110117`


| Phase      | Target TPS | Achieved | Avg ms | Errors |
| ---------- | ---------- | -------- | ------ | ------ |
| 01-warmup  | 10         | 10.6/s   | 84.7   | 0.00%  |
| 02-ramp-50 | 50         | 50.8/s   | 83.5   | 0.00%  |
| 03-target  | 100        | 100.6/s  | 82.1   | 0.00%  |
| 04-stress  | 200        | 200.7/s  | 81.1   | 0.00%  |
| 05-peak    | 500        | 465.2/s  | 79.7   | 0.02%  |


## Load test — max throughput

Run ID: `max-20260612-110647`  
Ramp stopped at 3,000 TPS (1.89% errors, above 1% threshold).


| Target TPS | Achieved  | Avg ms | Errors |
| ---------- | --------- | ------ | ------ |
| 500        | 506.3/s   | 79.6   | 0.00%  |
| 750        | 758.8/s   | 78.4   | 0.00%  |
| 1,000      | 1,012.2/s | 78.6   | 0.15%  |
| 1,500      | 1,518.6/s | 78.5   | 0.00%  |
| 2,000      | 2,022.5/s | 82.8   | 0.17%  |
| 2,500      | 2,526.7/s | 81.2   | 0.12%  |
| 3,000      | 3,027.2/s | 105.9  | 1.89%  |


Best sustainable throughput: **~3,027 TPS**.

## Reproduce

```bash
mvn clean verify -Pcoverage
docker compose build gateway
trivy image --scanners vuln telecom-bridge-gateway:latest
export JMETER_HOME=/path/to/apache-jmeter
docker compose up --build -d
./load-test/run-incremental-load.sh
./load-test/run-max-throughput.sh
```

