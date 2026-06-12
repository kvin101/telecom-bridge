# Telecom Bridge

REST to Diameter charging gateway.

## Modules

- `telecom-bridge-domain` — models, use cases
- `telecom-bridge-infrastructure` — Netty Diameter client
- `telecom-bridge-application` — gateway service
- `telecom-bridge-simulator` — Diameter peer simulator

## Build

```bash
mvn clean verify
```

Coverage: `mvn clean verify -Pcoverage` — HTML at `docs/coverage-report/index.html` (see [report.md](report.md)).

## Run with Docker

```bash
docker compose up --build
```

| Service    | URL                      |
|------------|--------------------------|
| Gateway    | http://localhost:8080    |
| Simulator  | tcp://localhost:3868     |
| Prometheus | http://localhost:9090    |
| Grafana    | http://localhost:3000    |

Grafana login: `admin` / `admin`.

## Run locally

```bash
# terminal 1
mvn -q -pl telecom-bridge-simulator -am package -DskipTests
java -jar telecom-bridge-simulator/target/telecom-bridge-simulator-1.0.0-SNAPSHOT.jar

# terminal 2
mvn -q -pl telecom-bridge-application -am package -DskipTests
java -jar telecom-bridge-application/target/telecom-bridge-application-1.0.0-SNAPSHOT.jar
```

```bash
curl -X POST http://localhost:8080/api/v1/charge \
  -H 'Content-Type: application/json' \
  -d '{"msisdn":"918589034213","requestedUnits":100,"serviceContextId":"voice@local"}'
```

Optional idempotency header: `Idempotency-Key: <unique-id>`.

## Load tests

Requires [Apache JMeter](https://jmeter.apache.org/). Set `JMETER_HOME` if `jmeter` is not on your PATH.

| Script | What it does |
|--------|--------------|
| `load-test/run-load-test.sh` | Single run at fixed TPS (default 100 TPS, 5000 loops/thread) |
| `load-test/run-incremental-load.sh` | Phased ramp: 10 → 500 TPS |
| `load-test/run-max-throughput.sh` | Ramp TPS until errors spike |
| `load-test/capture-pcap.sh` | PCAP from the gateway container (8080 + 3868) |

Shared JMeter plan: `load-test/charge-load-test.jmx`.

```bash
LOOPS=60 ./load-test/run-load-test.sh
LOOPS=5000 ./load-test/run-load-test.sh

docker compose up --build -d
./load-test/run-max-throughput.sh
```

Output lands in `load-test/results/` (gitignored). See [report.md](report.md) for recorded numbers.

## Observability

- JSON logs in `logs/`
- Metrics at `/actuator/prometheus`
- Grafana dashboard: Telecom Bridge Performance

## PCAP fixtures

Unit tests use `trace08042026144.pcap` from test resources to validate Diameter codec encoding.
