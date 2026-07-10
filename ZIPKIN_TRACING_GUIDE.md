# Micrometer + Zipkin Distributed Tracing Guide

## Overview

All microservices in the AuctionDeck platform now have **Micrometer Tracing** with **Zipkin** integration for distributed tracing. This allows you to track requests as they flow through multiple services.

## What Was Added

### 1. Docker Compose - Zipkin Service

Added Zipkin container to `docker-compose.yml`:
- **Port**: 9411 (Zipkin UI accessible at http://localhost:9411)
- **Storage**: In-memory (for production, use persistent storage)
- **Network**: Connected to auction-net

### 2. Dependencies Added to All Services

All microservices now include in their `pom.xml`:
```xml
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-tracing-bridge-brave</artifactId>
</dependency>
<dependency>
    <groupId>io.zipkin.reporter2</groupId>
    <artifactId>zipkin-reporter-brave</artifactId>
</dependency>
```

### 3. Configuration Added to All Services

Each `application.yml` now includes:
```yaml
management:
  tracing:
    sampling:
      probability: ${MANAGEMENT_TRACING_SAMPLING_PROBABILITY:1.0}
  zipkin:
    tracing:
      endpoint: ${ZIPKIN_BASE_URL:http://localhost:9411}/api/v2/spans
```

### 4. Environment Variables

The following environment variables are set in docker-compose.yml:
- `ZIPKIN_BASE_URL=http://zipkin:9411`
- `MANAGEMENT_TRACING_SAMPLING_PROBABILITY=1.0` (100% sampling for dev)

## How to Use

### 1. Start the Services

```bash
# Build all services
mvn clean install -DskipTests

# Start with Docker Compose
docker-compose up -d

# Or rebuild and start
docker-compose up -d --build
```

### 2. Access Zipkin UI

Open your browser and navigate to:
```
http://localhost:9411
```

### 3. Generate Some Traffic

Make API calls through the API Gateway (port 8080):

```bash
# Example: Login request
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"user@example.com","password":"password"}'

# Example: Get tournaments
curl http://localhost:8080/api/tournaments \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

### 4. View Traces in Zipkin

1. Go to http://localhost:9411
2. Click "Run Query" to see recent traces
3. Click on any trace to see:
   - **Service calls** - Which services were involved
   - **Timing** - How long each service took
   - **Dependencies** - Service dependency graph
   - **Errors** - Any failures in the request flow

## Understanding Traces

### Trace Structure

Each trace represents a single request and shows:
- **Trace ID**: Unique identifier for the entire request
- **Span ID**: Unique identifier for each service call
- **Service Name**: Which service handled the request
- **Duration**: Time taken by each service
- **Tags**: Additional metadata (HTTP method, status code, etc.)

### Example Flow

```
API Gateway (span 1)
  └─> Auth Service (span 2)
       └─> Database query (span 3)
  └─> Tournament Service (span 4)
       └─> Database query (span 5)
       └─> Kafka publish (span 6)
```

## Configuration Options

### Sampling Probability

Controls what percentage of requests to trace:

```yaml
management:
  tracing:
    sampling:
      probability: 1.0  # 100% (dev/staging)
                        # 0.1  # 10% (production - to reduce overhead)
```

### Zipkin Endpoint

Change where traces are sent:

```yaml
management:
  zipkin:
    tracing:
      endpoint: http://your-zipkin-server:9411/api/v2/spans
```

## Troubleshooting

### Traces Not Appearing

1. **Check Zipkin is running:**
   ```bash
   docker ps | grep zipkin
   ```

2. **Check service logs for tracing errors:**
   ```bash
   docker logs auth-service | grep -i zipkin
   ```

3. **Verify Zipkin endpoint is reachable:**
   ```bash
   curl http://localhost:9411/health
   ```

### High Memory Usage

If Zipkin uses too much memory with in-memory storage:
- Reduce sampling probability in production
- Configure persistent storage (MySQL, Elasticsearch)
- Set retention policies

## Advanced Features

### Custom Spans

Add custom instrumentation in your code:

```java
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.Span;

@Service
public class MyService {
    private final Tracer tracer;
    
    public MyService(Tracer tracer) {
        this.tracer = tracer;
    }
    
    public void myMethod() {
        Span span = tracer.nextSpan().name("custom-operation").start();
        try {
            // Your business logic
            span.tag("custom.key", "custom.value");
        } finally {
            span.end();
        }
    }
}
```

### Baggage Propagation

Pass custom data across services:

```java
import io.micrometer.tracing.BaggageInScope;

try (BaggageInScope userId = tracer.createBaggage("userId", "12345")) {
    // This value will be propagated to downstream services
}
```

### Correlation IDs in Logs

Add trace IDs to your logs:

```yaml
logging:
  pattern:
    console: "%d{HH:mm:ss.SSS} [%t] [%X{traceId}/%X{spanId}] %-5level %logger{36} - %msg%n"
```

## Production Recommendations

1. **Set sampling to 10-20%** to reduce overhead:
   ```yaml
   management.tracing.sampling.probability: 0.1
   ```

2. **Use persistent storage** (Elasticsearch, MySQL):
   ```yaml
   # In docker-compose.yml for Zipkin
   environment:
     STORAGE_TYPE: elasticsearch
     ES_HOSTS: http://elasticsearch:9200
   ```

3. **Enable only necessary actuator endpoints**:
   ```yaml
   management:
     endpoints:
       web:
         exposure:
           include: health,info
   ```

4. **Monitor Zipkin resource usage** and scale as needed

## Service Coverage

All services now have tracing enabled:
- ✅ API Gateway
- ✅ Auth Service
- ✅ Tournament Service
- ✅ Team Service
- ✅ Player Service
- ✅ Auction Service

## Next Steps

1. **Explore Traces**: Make API calls and observe the request flow
2. **Analyze Performance**: Identify slow services or database queries
3. **Debug Issues**: Use traces to troubleshoot errors across services
4. **Set Alerts**: Configure alerts for high latency or error rates
5. **Optimize**: Use insights to improve service performance

## References

- [Micrometer Tracing Documentation](https://micrometer.io/docs/tracing)
- [Zipkin Documentation](https://zipkin.io/pages/quickstart.html)
- [Spring Boot Observability](https://docs.spring.io/spring-boot/reference/actuator/tracing.html)
