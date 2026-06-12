# Hackathon Challenge: The "Telecom-Bridge"

# Gateway

## 1. Objective

Build a high-performance **REST-to-Diameter Gateway** microservice. The service must accept a
JSON request via REST, initiate an asynchronous Diameter Credit Control Request (CCR) to a
simulator, and return the Diameter Credit Control Answer (CCA) back to the REST caller.

## 2. Technical Requirements

### A. The REST Microservice (Java)

- **Framework:** Spring Boot 3.x or Quarkus
- **Endpoint:** POST /api/v1/charge
- **Input Payload:**

JSON

- **Behavior:** The request must be handled **non-blocking/asynchronously**. The thread
    handling the HTTP request should not sit idle waiting for the Diameter response.

### B. Async Diameter Client (The Core Challenge)

- **Protocol:** Diameter over TCP (or SCTP if supported by your environment).
- **Trace-Based Implementation:** You are provided with a PCAP Summary Description (see
    below). Your client must implement the **Diameter Ro/Gy Interface** (Credit Control
    Application).
- **Connection Management:**
    - Maintain a persistent connection to the server.
    - Handle **CER/CEA** (Capabilities Exchange) on startup.
    - Handle **DWR/DWA** (Device Watchdog) to keep the connection alive.
- **Async Logic:** Use CompletableFuture, Netty, or Project Reactor to match the outgoing Hop-
    by-Hop Identifier with the incoming response.

### C. Diameter Server Simulator

- Create a simple standalone Java application (or a sub-module) that:
    - Listens on port 3868.
    - Accepts Diameter connections.
    - Responds to **CCR** (Credit Control Request) with a **CCA** (Credit Control Answer)
       after a simulated processing delay of 50ms–100ms.


### D. Load Testing

- **Target:** Perform a load test at **100 TPS** for a total of **0.5 million transactions** , and provide
    the resulting **PCAP trace**.
- **Tool:** Use JMeter, Gatling, or a custom script.
- **Constraint:** The system must maintain stable memory usage and a response time latency
    (p95) under 100ms during the 100 TPS load.

## 3. PCAP Context (The "Trace")

Since this is a task description, assume the provided PCAP contains the following flow:

1. **Frame 1 (CER):** Client sends Capabilities-Exchange-Request (Vendor-Id: 0, Auth-
    Application-Id: 4).
2. **Frame 2 (CEA):** Server responds with Result-Code: 2001 (Success).
3. **Frame 3 (CCR):** Client sends Credit-Control-Request (Type: INITIAL_REQUEST,
    Subscription-Id: MSISDN).
4. **Frame 4 (CCA):** Server responds with Credit-Control-Answer (Result-Code: 2001).

_The developer must implement the AVPs (Attribute-Value Pairs) exactly as structured in standard
RFC 6733 / RFC 4006._

## 4. Deliverables

1. **Source Code:** A GitHub repository link containing:
    - The Microservice code.
    - The Diameter Simulator code.
    - A README.md with setup instructions.
2. **The PCAP Trace:**
    - A file named transaction_flow.pcap generated from your local environment (using
       Wireshark/tcpdump).
    - It must show: The REST call (loopback/interface) followed by the Diameter
       CER/CEA and at least 5-10 CCR/CCA transactions.
3. **Load Test Report:** A screenshot or log showing the successful 100 TPS execution.

## 5. Evaluation Criteria (Lead Level)

```
Criteria What we are looking for
Concurrency
Management
```
```
How is the REST-to-Diameter mapping handled? Are you using a
ConcurrentHashMap to track Hop-by-Hop IDs?
Protocol Accuracy Correct implementation of Diameter Header (Command Codes, Application IDs) and AVP padding.
Resource
Management
```
```
Proper closing of TCP sockets, thread pool configuration, and avoiding
memory leaks under load.
```

```
Error Handling What happens if the Diameter Server is down? Does the REST API return a 504 Gateway Timeout or 503 Service Unavailable?
Lead Developer
Maturity
```
```
Code cleanliness, meaningful logs (SLF4J), unit tests for AVP
encoding/decoding, and Dockerization (optional but preferred).
```
## 6. Getting Started (Helpful Tips)

- **Libraries:** You may use jDiameter, Netty, or build a custom Socket buffer handler.
- **SCTP vs TCP:** For the sake of the hackathon, **TCP** is acceptable unless the candidate wants
    to demonstrate advanced SCTP knowledge using sun.nio.ch.SctpChannel.
- **Testing:** Use Wireshark with the "DIAMETER" filter to debug your packet structure.


