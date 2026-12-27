# Circuit Breaker Demo

A small Spring Boot app that shows how a [Resilience4j](https://resilience4j.readme.io/docs/circuitbreaker) circuit breaker opens, half-opens and closes when an external service is unreliable.

## How it works

```
GET /call-external-service  (this app, port 8080)
        |
        v
DemoController              calls the service 15 times in a loop
        |
        v
ExternalServiceCaller       @CircuitBreaker(name = "backendA"), 2s timeout
        |
        v
GET http://localhost:8086/call   (external service)
```

If a call fails, or the circuit is open, `fallback()` returns `Service unavailable`.

| State | Behaviour |
|---|---|
| `CLOSED` | Calls go through and their results are recorded |
| `OPEN` | Calls are rejected immediately without reaching the service |
| `HALF_OPEN` | A few trial calls go through to decide whether to close or reopen |

| Class | Purpose |
|---|---|
| `DemoController` | Exposes `/call-external-service` |
| `ExternalServiceCaller` | Makes the external call, with the circuit breaker, timeout and fallback |
| `CircuitBreakerLogger` | Logs state changes and half-open trial calls |

## Requirements

- JDK 17 or later
- An external service on port 8086 that responds to `GET /call`

### External service

Any Spring Boot app on port 8086 with this controller will do. Every other call sleeps for 60 seconds, so it hits this app's 2-second timeout and counts as a failure.

```java
@RestController
public class DummyController {

    AtomicInteger atomicInteger = new AtomicInteger(0);

    @GetMapping("/call")
    public void dummy() throws InterruptedException {
        if (atomicInteger.getAndIncrement() % 2 == 0)
            Thread.sleep(60000);
    }
}
```

## Run

Start the external service, then:

```bash
./gradlew bootRun
```

If Gradle says it needs JVM 17 or later, select a newer JDK first. On macOS:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 17+)
```

Run the tests with `./gradlew test`.

## Try it

1. Send a request. It takes about 6 seconds because three calls time out.

   ```bash
   curl http://localhost:8080/call-external-service
   ```

2. Wait more than 10 seconds, then send it again.

The response is always `dummy response`. The results of the individual calls are in the application console.

Expected results, starting with both apps freshly started:

| Request | Calls | Result |
|---|---|---|
| First | fail, ok, fail, ok, fail | 60% failed: `CLOSED` to `OPEN`. The other 10 are rejected |
| Second | trial: ok, fail, ok | 33% failed: `OPEN` to `HALF_OPEN` to `CLOSED` |
| Second, continued | fail, ok, fail, ok, fail | 60% failed: `CLOSED` to `OPEN`. The other 7 are rejected |

Log output for the second request (shortened):

```
State changed: State transition from OPEN to HALF_OPEN
HALF_OPEN trial call -> SUCCESS
HALF_OPEN trial call -> FAILED: I/O error on GET request for "http://localhost:8086/call": Read timed out
HALF_OPEN trial call -> SUCCESS
State changed: State transition from HALF_OPEN to CLOSED
State changed: State transition from CLOSED to OPEN
```

Successful calls print `null` because `/call` returns an empty body.

## Configuration

Circuit breaker settings in `src/main/resources/application.yaml`:

| Setting | Value | Meaning |
|---|---|---|
| `slidingWindowSize` | 10 | Failure rate is based on the last 10 calls |
| `minimumNumberOfCalls` | 5 | Calls needed before the failure rate is calculated |
| `failureRateThreshold` | 50 | Opens at a failure rate of 50% or more |
| `waitDurationInOpenState` | 10s | Minimum time to stay open before trial calls |
| `permittedNumberOfCallsInHalfOpenState` | 3 | Number of trial calls |

`backendA` is only a name. It must match in `application.yaml`, `@CircuitBreaker` and `CircuitBreakerLogger`.

## Monitoring

| URL | Shows |
|---|---|
| http://localhost:8080/actuator/circuitbreakers | State, failure rate and call counts |
| http://localhost:8080/actuator/circuitbreakerevents | Recent errors, rejected calls and state changes |
| http://localhost:8080/actuator/health | App health, including the circuit breaker |
| http://localhost:8080/actuator/metrics | Available metrics |

These endpoints have no authentication, so restrict them before deploying anywhere.

## Good to know

- **`spring-boot-starter-aspectj` is required.** Without it, `@CircuitBreaker` is silently ignored and the fallback never runs.
- **The timeout matters.** Without it, a slow call eventually returns successfully and is not counted as a failure.
- **Moving to `HALF_OPEN` needs a call.** After 10 seconds the state still shows `OPEN` until the next call arrives.
