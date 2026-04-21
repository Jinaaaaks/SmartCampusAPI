# Smart Campus API

## Overview

A RESTful API built with JAX-RS(Jersey 2.41) and Grizzly Http Server for managing campus rooms and sensors. The system supports room management, sensor registration, historical reading tracking and comprehensive error handling.

## Tech Stack

- Java 17
- JAX-RS (Jersey 2.41)
- Grizzly HTTP Server
- Jackson (JSON serialization)
- Maven

## How to Build & Run

1. Clone the repo: `git clone https://github.com/Jinaaaaks/SmartCampusAPI.git`
2. Open in Apache NetBeans 18
3. Right click project → Build (downloads all Maven dependencies)
4. Right click `Main.java` → Run File
5. API runs at: `http://localhost:8080/api/v1`

## Sample curl Commands

```bash
# 1. Get API discovery info
curl http://localhost:8080/api/v1/discovery

# 2. Create a room
curl -X POST http://localhost:8080/api/v1/rooms \
  -H "Content-Type: application/json" \
  -d '{"id":"LIB-301","name":"Library Quiet Study","capacity":40}'

# 3. Get all rooms
curl http://localhost:8080/api/v1/rooms

# 4. Create a sensor with valid roomId
curl -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"TEMP-001","type":"Temperature","status":"ACTIVE","currentValue":0.0,"roomId":"LIB-301"}'

# 5. Filter sensors by type
curl "http://localhost:8080/api/v1/sensors?type=Temperature"

# 6. Add a sensor reading
curl -X POST http://localhost:8080/api/v1/sensors/TEMP-001/readings \
  -H "Content-Type: application/json" \
  -d '{"value":23.5}'

# 7. Get reading history for a sensor
curl http://localhost:8080/api/v1/sensors/TEMP-001/readings

# 8. Try to delete a room with sensors (expect 409)
curl -X DELETE http://localhost:8080/api/v1/rooms/LIB-301

# 9. Try sensor with fake roomId (expect 422)
curl -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"X-001","type":"CO2","status":"ACTIVE","currentValue":0.0,"roomId":"FAKE"}'

# 10. Try posting reading to MAINTENANCE sensor (expect 403)
curl -X POST http://localhost:8080/api/v1/sensors/TEMP-002/readings \
  -H "Content-Type: application/json" \
  -d '{"value":19.0}'
```

---

## API Design Overview

### Resource Hierarchy

```
/api/v1/
├── discovery          → API metadata and resource links
├── rooms/             → Room management
│   └── {roomId}       → Single room operations
└── sensors/           → Sensor management
    └── {sensorId}/
        └── readings/  → Reading history per sensor
```

### HTTP Status Codes Used

| Code | Meaning               | When Used                               |
| ---- | --------------------- | --------------------------------------- |
| 200  | OK                    | Successful GET                          |
| 201  | Created               | Successful POST                         |
| 204  | No Content            | Successful DELETE                       |
| 403  | Forbidden             | Reading posted to MAINTENANCE sensor    |
| 404  | Not Found             | Resource doesn't exist                  |
| 409  | Conflict              | Delete room with sensors / duplicate ID |
| 422  | Unprocessable Entity  | Sensor references non-existent room     |
| 500  | Internal Server Error | Unexpected server error                 |

---

## Report: Answers to Coursework Questions

### Part 1.1 - JAX-RS Resource Lifecycle

By default, JAX-RS creates a new resource class instance for every incoming HTTP request. This is known as request-scoped instantiation. Each request gets its own isolated object, which prevents shared state between concurrent requests and avoids thread interference at the instace level.

However, this architectural decision has a direct impact on in-memory data management. Since a new resource instance is created per request, instance-level fields cannot be used to store shared data - any data stored in an instance variable would be lost after the request completes. To maintain presistent, shared stated across all requests, data must be stored in static field outside the resource class, as implemented in DataStore class in this project.

Furthermore, because multiple requests can arrive simultaneously and all share the same static DataStore, thread safety becomes critical. A standad HashMap is not thread-safe and can produce race conditions or data corruption under concurrent access. To address this, ConcurrentHashMap is used throughout this project. ConcurrentHashMap allows multiple threads to read and write simultaneously without data loss, making it the appropriate choice for request-scoped JAX-RS architecture with shared in-memory state.

### Part 1.2 - HATEOAS

Hypermedia As The Engine Of Application State (HATEOAS) is considered as a hallmark of advanced RESTful design because it makes APIs self-documenting and self-navigable. Rather than returing only raw data, a HATEOAS-compliant API embeds navigational links within its responses, guiding the client toward related resources and available actions.

For client developers, this approach offers significant advantages over static documentation. With static documentation, developers must read external docs, memorise URL structures, and manually construct endpoint paths which becomes outdated whenever the API changes. With HATEOAS, the API itself communicates what actions are possible and where to fine related resources. This reduces coupling between client and server, as client follow links dynamically rather than hardcoding URLs. It also improves discoverability, making the API accessible to new developers who can explore it organically, much like navigationg a website through clickable link rather than memorising every URL.

### Part 2.1 - Returning IDs vs Full Objects in Lists

When returing a list of rooms, there are two design approaches with different trade-offs. Returning only IDs produces a minimal response with very low network overhead, which is beneficial when dealing with thousands of resources or bandwidth-constrained enivronments. However, this forces the client to make a subsequent request for each ID to retrieve the full details, resulting in N+1 request problem - one request for the list plus one per item.

Returning full objects gives the client everything it needs in a single request, reducing round trips and improving response times for the client. The trade-off is a large payload, which can be costly when the collection is very large. For this Smart Campus system, returning full room objects is the preferred approach since the dataset is small and the additional metadata such as capacity and sensorlds is immediately useful to the client.

### Part 2.2 - Idempotency of DELETE

The DELETE operation is idempotent in this implementation. Idempotency means that making the same request multiple times produces the same system state as making it once.

If a client sends DELETE/api/v1/rooms/LIB-301 and the room exists with no sensors, the room is removed and a 204 No Content is returned. If the same request is sent again, the room no longer exists and a 404 Not Found is returned. While the response code differs between the first and second call, the state of system is identical after both calls - the room is gone in both cases. This satisfies the REST definition of idempotency, which concerns the server state rather than the response code. The client can safely retry a DELETE request without risk of unintended side effects.

### Part 3.1 - @Consumes and Content-Type Mismatch

The @Consumes(MediaType.APPLICATION_JSON) annotation declares that the endpoint only accepts requests with a Content-Type of application/json. If a client sends a request with a different Content-Type header, such as text/plain or application/xml, JAX-RS intercepts the request before it reaches the resource method and automatically returns an HTTP 415 Unsupported Media Type response. The method body never executes.

This is handled entirely by the JAX-RS runtime as a content negotiation mechanism. It protects the endpoint from receiving data in an unexpected format that Jackson cannot deserialise into the target Java object, preventing potential parsing errors and ensuring consistent data integrity across all POST operations.

### Part 3.2 - @QueryParam vs Path Parameter for Filtering

Query parameters and path parameters serve fundamentally different purposes in REST design. Path parameters identify a specific resource - for example, /sensors/TEMP-001 identifies one unique sensor. Query parameters modify how a collection is retrieved -they represent filters, sorts, or pagination instructions applied to a collection.

Using a path parameter for filtering, such as /sensors/type/CO2, implies that type/CO2 is itself a resource that exists at that path, which is semantically incorrect. A filter is not a resource - it is an instruction. Query parameters are also naturally optional, meaning /sensors works without any filter while /sensors?type=CO2 applies the filter when needed. This makes the API more flexible and intuitive. Additionally, combining multiple filters is straightforward with query parameters, for example /sensors?type=CO2&status=ACTIVE, whereas combining path segments for the same purpose would produce awkward and non-standard URLs.

### Part 4.1 - Sub-Resource Locator Pattern

The Sub-Resource Locator pattern provides significant architectural benefits in large APIs by promoting separation of concerns and delegation of responsibility. Rather than defining every nested route inside a single controller class, the locator pattern delegates handling of sub-paths to dedicated resource classes.

In this project, SensorResource handles sensor-level operations and delegates all reading-related operations to SensorReadingResource via a locator method. This means each class has a single, well-defined responsibility. As the API grows - for example, adding /sensors/{id}/alerts or /sensors/{id}/calibrations - each concern gets its own class without bloating the parent. This improves readability, maintainability, and testability since each class can be developed, tested, and modified independently. Compared to a single massive controller class, this approach scales cleanly and reflects the hierarchical structure of the domain in the code architecture.

### Part 5.2 - Why 422 is More Semantically Accurate than 404

HTTP 404 Not Found indicates that the requested URL endpoint does not exist on the server. HTTP 422 Unprocessable Entity indicates that the server understood the request, the URL is valid, and the JSON is well-formed, but the semantic content of the payload is invalid.

When a client POSTs a sensor with a roomId that does not exist, the endpoint /api/v1/sensors is perfectly valid and the JSON structure is correct. The problem is that a value inside the payload references a resource that does not exist. Returning 404 would mislead the client into thinking the sensors endpoint itself is missing. Returning 422 communicates precisely that the endpoint exists and the format is correct, but the referenced entity within the body is invalid. This gives the client actionable information - fix the roomId value, not the URL.

### Part 5.4 - Cybersecurity Risks of Exposing Stack Traces

Exposing raw Java stack traces to external API consumers presents serious security risks. A stack trace reveals the internal package structure and class names of the application, such as com.smartcampus.resource.RoomResource, which allows an attacker to map the codebase and identify targets for further probing.

Stack traces also expose the exact library names and versions in use, such as jersey-server-2.41 or grizzly-http-server. Attackers can cross-reference these versions against publicly known CVE databases to identify unpatched vulnerabilities and craft targeted exploits. Additionally, the line numbers and method names visible in a stack trace reveal internal logic flow, helping attackers understand how to trigger specific error conditions deliberately. This technique, known as information disclosure or technical fingerprinting, is a recognised attack vector in the OWASP Top 10. The GlobalExceptionMapper in this project prevents all of this by catching every unexpected error and returning only a generic message with no technical details.

### Part 5.5 - JAX-RS Filters vs Manual Logging

Using JAX-RS filters for cross-cutting concerns like logging is significantly superior to manually inserting Logger.info() statements inside every resource method. Filters implement the DRY principle - Don't Repeat Yourself - by writing the logging logic once and having it apply automatically to every request and response in the entire application.

With manual logging, every new endpoint added requires the developer to remember to add logging statements. This is error-prone and guarantees inconsistency over time - some endpoints will inevitably be missing logs, creating blind spots in observability. Changing the log format requires updating every method individually. With a filter, the format is changed in one place and the update propagates everywhere instantly. Filters also keep resource methods clean and focused on business logic only, with no infrastructure concerns mixed in. This separation of concerns makes the codebase easier to read, maintain, and extend.
