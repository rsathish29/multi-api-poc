# Multi-API POC Application

A comprehensive Spring Boot application demonstrating multiple API protocols and advanced server configurations:

- **REST** (HTTP/JSON) with Streaming support
- **gRPC** (Protocol Buffers over HTTP/2)
- **GraphQL** (Query Language)
- **WebSocket** (STOMP for real-time)
- **HTTPS/HTTP** (Dual connector setup)
- **HTTP/2** (Enabled over TLS)

All APIs operate on the same `Product` domain model, allowing you to compare and contrast the different approaches.

---

## Table of Contents

- [Prerequisites](#prerequisites)
- [Quick Start](#quick-start)
- [API Endpoints](#api-endpoints)
  - [REST API](#rest-api)
  - [Streaming REST API](#streaming-rest-api)
  - [GraphQL API](#graphql-api)
  - [gRPC API](#grpc-api)
  - [WebSocket API](#websocket-api)
- [When to Use Which API](#when-to-use-which-api)
- [Deep Dive: Concepts](#deep-dive-concepts)
  - [REST vs GraphQL vs gRPC](#rest-vs-graphql-vs-grpc)
  - [The N+1 Query Problem](#the-n1-query-problem)
  - [Connection Reuse & Streaming](#connection-reuse--streaming)
  - [HTTP/HTTPS Configuration](#httphttps-configuration)
  - [Tomcat Connectors](#tomcat-connectors)
  - [Thread Pool Configuration](#thread-pool-configuration)
- [Project Structure](#project-structure)
- [Troubleshooting](#troubleshooting)

---

## Prerequisites

- Java 17 or later
- Maven 3.8+
- (Optional) gRPC tools: `grpcurl` or Postman
- (Optional) WebSocket client or browser dev tools

---

## Quick Start

### 1. Build the Application

```bash
cd multi-api-poc
mvn clean compile
```

> **Note:** The first build will generate gRPC classes from the `.proto` file.

### 2. Run the Application

```bash
mvn spring-boot:run
```

### 3. Available Ports

| Port | Protocol | Description |
|------|----------|-------------|
| **8080** | HTTP | REST, GraphQL, WebSocket, Streaming |
| **8443** | HTTPS | REST, GraphQL, WebSocket, Streaming (with HTTP/2) |
| **9090** | gRPC | gRPC services (HTTP/2 native) |

### 4. Sample Data

On startup, 7 sample products are created:
- Electronics: MacBook, iPhone, Headphones, Keyboard
- Furniture: Chair, Desk
- Books: Clean Code

---

## API Endpoints

### REST API

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/products` | List all products |
| GET | `/api/products/{id}` | Get product by ID |
| POST | `/api/products` | Create new product |
| PUT | `/api/products/{id}` | Update product |
| DELETE | `/api/products/{id}` | Delete product |
| GET | `/api/products/search?name={name}` | Search by name |
| GET | `/api/products/category/{category}` | Get by category |

#### Examples

```bash
# HTTP
curl http://localhost:8080/api/products

# HTTPS (use -k for self-signed cert)
curl -k https://localhost:8443/api/products

# HTTP/2 over HTTPS
curl -k --http2 https://localhost:8443/api/products/1

# Create a product
curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "New Product",
    "description": "A great product",
    "price": 99.99,
    "category": "Electronics"
  }'
```

---

### Streaming REST API

Demonstrates connection reuse and real-time data streaming.

| Endpoint | Description |
|----------|-------------|
| GET `/api/stream/products/sse` | Server-Sent Events stream of products |
| GET `/api/stream/products/ndjson` | Newline-Delimited JSON stream |
| GET `/api/stream/prices?durationSeconds=30` | Real-time price feed |
| GET `/api/stream/prices/subscribe` | Subscribe to price updates (Pub/Sub) |
| POST `/api/stream/prices/publish?productId=1&newPrice=99.99` | Publish price update |
| GET `/api/stream/large-data?lines=50` | Chunked transfer demo |

#### Server-Sent Events (SSE)

```bash
# Stream products one by one (connection stays open)
curl -N http://localhost:8080/api/stream/products/sse
```

Output:
```
event: start
data: {"message":"Starting product stream","totalProducts":7}

event: product
id: 1
data: {"id":1,"name":"MacBook Pro","price":2499.00}

event: product
id: 2
data: {"id":2,"name":"iPhone 15","price":999.00}

event: complete
data: {"message":"Stream completed","totalSent":7}
```

#### NDJSON Streaming

```bash
curl -N http://localhost:8080/api/stream/products/ndjson
```

#### Pub/Sub Pattern (Multiple Subscribers)

```bash
# Terminal 1: Subscribe
curl -N http://localhost:8080/api/stream/prices/subscribe

# Terminal 2: Subscribe (another client)
curl -N http://localhost:8080/api/stream/prices/subscribe

# Terminal 3: Publish (both subscribers receive it!)
curl -X POST "http://localhost:8080/api/stream/prices/publish?productId=1&newPrice=999.99"
```

---

### GraphQL API

**Endpoint:** `http://localhost:8080/graphql` or `https://localhost:8443/graphql`

**GraphiQL UI:** `http://localhost:8080/graphiql`

#### Queries

```graphql
# Get all products
query {
  products {
    id
    name
    price
    category
  }
}

# Get product by ID
query {
  product(id: "1") {
    id
    name
    description
    price
    createdAt
  }
}

# Search products
query {
  searchProducts(name: "MacBook") {
    id
    name
    price
  }
}
```

#### Mutations

```graphql
# Create a product
mutation {
  createProduct(input: {
    name: "New GraphQL Product"
    description: "Created via GraphQL"
    price: 199.99
    category: "Electronics"
  }) {
    id
    name
    createdAt
  }
}

# Delete a product
mutation {
  deleteProduct(id: "1") {
    success
    message
  }
}
```

#### Using curl

```bash
curl -X POST http://localhost:8080/graphql \
  -H "Content-Type: application/json" \
  -d '{"query": "{ products { id name price } }"}'
```

---

### gRPC API

**Port:** 9090 (HTTP/2 native)

```bash
# List services
grpcurl -plaintext localhost:9090 list

# Get all products
grpcurl -plaintext localhost:9090 product.ProductService/ListProducts

# Get product by ID
grpcurl -plaintext -d '{"id": 1}' localhost:9090 product.ProductService/GetProduct

# Stream products (server streaming)
grpcurl -plaintext localhost:9090 product.ProductService/StreamProducts

# Create product
grpcurl -plaintext -d '{
  "name": "gRPC Product",
  "description": "Created via gRPC",
  "price": "299.99",
  "category": "Electronics"
}' localhost:9090 product.ProductService/CreateProduct
```

---

### WebSocket API

**Endpoint:** `ws://localhost:8080/ws`

#### Destinations

| Send To | Subscribe To |
|---------|--------------|
| `/app/products/create` | `/topic/products/created` |
| `/app/products/update` | `/topic/products/updated` |
| `/app/products/delete` | `/topic/products/deleted` |
| `/app/products/list` | `/topic/products/list` |

---

## When to Use Which API

### Decision Matrix

```
┌─────────────────────────────────────────┐
│  Do clients need flexibility in         │
│  what data they fetch?                  │
│    YES → GraphQL                        │
│    NO  → Continue below                 │
└─────────────────────────────────────────┘
           │
           ▼
┌─────────────────────────────────────────┐
│  Is this service-to-service             │
│  communication?                         │
│    YES → gRPC (performance)             │
│    NO  → Continue below                 │
└─────────────────────────────────────────┘
           │
           ▼
┌─────────────────────────────────────────┐
│  Need real-time bidirectional           │
│  communication?                         │
│    YES → WebSocket                      │
│    NO  → REST                           │
└─────────────────────────────────────────┘
```

### Comparison Table

| Aspect | REST | GraphQL | gRPC | WebSocket |
|--------|------|---------|------|-----------|
| **Format** | JSON | JSON | Protobuf (binary) | JSON |
| **Protocol** | HTTP/1.1 | HTTP/1.1 | HTTP/2 | WS |
| **Schema** | OpenAPI (optional) | SDL (required) | .proto (required) | None |
| **Best For** | Public APIs | Complex UIs | Microservices | Real-time |
| **Browser Support** | ✅ Full | ✅ Full | ❌ Limited | ✅ Full |
| **Streaming** | SSE, Chunked | Subscriptions | Native | Native |
| **Caching** | ✅ HTTP cache | ❌ Complex | ❌ No | ❌ No |
| **Learning Curve** | Low | Medium | High | Medium |

### Performance Comparison

```
Request/Response Size (same data):
┌──────────────────────────────────────────┐
│ REST (JSON)    ████████████████████ 100% │
│ GraphQL (JSON) ██████████████       70%  │
│ gRPC (Protobuf)████                 20%  │
└──────────────────────────────────────────┘
```

---

## Deep Dive: Concepts

### REST vs GraphQL vs gRPC

#### REST: Multiple Requests Problem

```bash
# Need user with orders and products - 3 requests!
GET /users/123
GET /users/123/orders
GET /orders/456/products
```

#### GraphQL: One Request

```graphql
query {
  user(id: "123") {
    name
    orders {
      id
      products { name price }
    }
  }
}
```

#### gRPC: High Performance

```
┌─────────────┐                      ┌─────────────┐
│   Client    │  ── Binary Data ──▶  │   Server    │
│             │  ◀── Binary Data ──  │             │
└─────────────┘      over HTTP/2     └─────────────┘
```

---

### The N+1 Query Problem

A performance anti-pattern where fetching N items triggers N additional queries.

#### The Problem

```sql
-- 1 query to get products
SELECT * FROM products;  -- Returns 100 products

-- Then N queries for each product's category
SELECT * FROM categories WHERE id = 1;
SELECT * FROM categories WHERE id = 2;
... (98 more queries)

-- Total: 101 queries!
```

#### The Solution: Batching

```sql
-- Just 2 queries
SELECT * FROM products;
SELECT * FROM categories WHERE id IN (1, 2, 3, ...);

-- Total: 2 queries
```

#### In Spring GraphQL: @BatchMapping

```java
@BatchMapping
public Map<Product, Category> category(List<Product> products) {
    // Called once with ALL products, not per product
    return categoryService.findByProductIds(products);
}
```

---

### Connection Reuse & Streaming

#### Traditional REST (Multiple Connections)

```
Client ─TCP─▶ Server (GET /product/1)
Client ◀───── Response
[Connection closed]

Client ─TCP─▶ Server (GET /product/2)  ← New connection!
Client ◀───── Response
[Connection closed]
```

#### Streaming (Single Connection)

```
Client ─TCP─▶ Server (GET /stream/products)
Client ◀───── {product 1}
Client ◀───── {product 2}   ← Same connection!
Client ◀───── {product 3}   ← Same connection!
[Connection closed when done]
```

#### SSE Event Format

```
event: product
id: 1
data: {"id":1,"name":"MacBook Pro","price":2499.00}

event: product
id: 2  
data: {"id":2,"name":"iPhone 15","price":999.00}
```

---

### HTTP/HTTPS Configuration

This application supports both HTTP and HTTPS simultaneously.

#### Current Setup

```
┌─────────────────────────────────────────┐
│  http://localhost:8080   ✅ HTTP        │
│  https://localhost:8443  ✅ HTTPS + HTTP/2│
│  localhost:9090          ✅ gRPC        │
└─────────────────────────────────────────┘
```

#### Configuration (application.yml)

```yaml
server:
  port: 8443              # HTTPS port
  http:
    port: 8080            # Additional HTTP port
  ssl:
    key-store: classpath:keystore.p12
    key-store-password: changeit
  http2:
    enabled: true         # HTTP/2 over HTTPS
```

#### Test HTTP/2

```bash
curl -k --http2 -v https://localhost:8443/api/products/1
# Look for: "using HTTP/2" and "HTTP/2 200"
```

---

### Tomcat Connectors

A **Connector** is Tomcat's component that listens for incoming connections on a specific port.

#### Architecture

```
                    ┌─────────────────────────────────────┐
                    │           TOMCAT SERVER             │
  HTTP Request      │  ┌─────────────────────────────┐   │
  ──────────────────│─▶│   HTTP CONNECTOR (:8080)    │   │
                    │  └──────────────┬──────────────┘   │
                    │                 │                   │
                    │                 ▼                   │
                    │  ┌─────────────────────────────┐   │
  HTTPS Request     │  │     SERVLET ENGINE          │───│─▶ Your App
  ──────────────────│─▶│                             │   │
                    │  └─────────────────────────────┘   │
                    │                 ▲                   │
                    │  ┌──────────────┴──────────────┐   │
                    │  │  HTTPS CONNECTOR (:8443)    │   │
                    │  │  + SSL/TLS                  │   │
                    │  └─────────────────────────────┘   │
                    └─────────────────────────────────────┘
```

#### Connector Properties

| Property | HTTP | HTTPS |
|----------|------|-------|
| Port | 8080 | 8443 |
| Scheme | http | https |
| Secure | false | true |
| SSL | None | keystore.p12 |

#### Adding Connectors Programmatically

```java
@Bean
public WebServerFactoryCustomizer<TomcatServletWebServerFactory> customizer() {
    return factory -> {
        Connector connector = new Connector("HTTP/1.1");
        connector.setPort(8080);
        connector.setScheme("http");
        connector.setSecure(false);
        factory.addAdditionalTomcatConnectors(connector);
    };
}
```

---

### Thread Pool Configuration

#### Default Settings

| Property | Default | Description |
|----------|---------|-------------|
| `server.tomcat.threads.max` | **200** | Max worker threads |
| `server.tomcat.threads.min-spare` | **10** | Min idle threads |
| `server.tomcat.accept-count` | **100** | Queue when threads exhausted |
| `server.tomcat.max-connections` | **8192** | Max TCP connections |

#### Visual Representation

```
┌────────────────────────────────────────────────────────────────────┐
│                        TOMCAT THREAD POOL                          │
│                                                                    │
│   min-spare: 10                              max-threads: 200     │
│   ┌────────────────────────────────────────────────────────────┐  │
│   │  [T1] [T2] [T3] ... [T10]  ...  [T200]                     │  │
│   │   ▲                                  ▲                      │  │
│   │   └── Always Ready            Max Limit ──┘                │  │
│   └────────────────────────────────────────────────────────────┘  │
│                                                                    │
│   accept-count: 100 (queue when all threads busy)                 │
│   ┌────────────────────────────────────────────────────────────┐  │
│   │  [Req1] [Req2] ... [Req100]                                │  │
│   │  If queue full → Connection Refused (503)                  │  │
│   └────────────────────────────────────────────────────────────┘  │
└────────────────────────────────────────────────────────────────────┘
```

#### Customizing

```yaml
server:
  tomcat:
    threads:
      max: 200
      min-spare: 10
    accept-count: 100
    connection-timeout: 20000
```

#### Capacity Formula

```
Max Concurrent Requests = max-threads + accept-count
                       = 200 + 100 = 300

Beyond 300 → Connection Refused (503)
```

---

## Project Structure

```
multi-api-poc/
├── pom.xml
├── src/main/
│   ├── java/com/poc/multiapi/
│   │   ├── MultiApiApplication.java
│   │   ├── DataInitializer.java
│   │   ├── config/
│   │   │   └── HttpHttpsConfig.java      # HTTP+HTTPS connectors
│   │   ├── model/
│   │   │   └── Product.java
│   │   ├── dto/
│   │   │   ├── ProductRequest.java
│   │   │   └── ProductResponse.java
│   │   ├── repository/
│   │   │   └── ProductRepository.java
│   │   ├── service/
│   │   │   └── ProductService.java
│   │   ├── rest/
│   │   │   ├── ProductRestController.java
│   │   │   ├── StreamingRestController.java  # SSE, NDJSON streaming
│   │   │   └── GlobalExceptionHandler.java
│   │   ├── grpc/
│   │   │   └── ProductGrpcService.java
│   │   ├── graphql/
│   │   │   ├── ProductGraphQLController.java
│   │   │   └── GraphQLConfig.java
│   │   └── websocket/
│   │       ├── WebSocketConfig.java
│   │       └── ProductWebSocketController.java
│   ├── proto/
│   │   └── product.proto
│   └── resources/
│       ├── application.yml
│       ├── keystore.p12              # SSL certificate
│       └── graphql/
│           └── schema.graphqls
└── README.md
```

---

## Additional Endpoints

| Endpoint | Description |
|----------|-------------|
| `http://localhost:8080/h2-console` | H2 Database Console |
| `http://localhost:8080/graphiql` | GraphQL Interactive UI |
| `http://localhost:8080/actuator/health` | Health check |

### H2 Console

- URL: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:productsdb`
- Username: `sa`
- Password: (empty)

---

## Troubleshooting

### gRPC classes not generated

```bash
mvn clean compile
```

### Port already in use

```bash
lsof -i :8080
lsof -i :8443
lsof -i :9090
```

### HTTPS certificate errors

Use `-k` flag with curl to skip certificate verification:

```bash
curl -k https://localhost:8443/api/products
```

### GraphiQL stuck on loading

GraphiQL loads JavaScript from CDN. If blocked (corporate firewall), use:
- **Altair** browser extension
- **Postman**
- Direct curl requests

---

## License

This is a POC application for educational purposes.
