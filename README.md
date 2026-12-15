# System Design

[![Java 17](https://img.shields.io/badge/Java-17-blue?logo=openjdk)](https://openjdk.org/)
[![Build](https://github.com/snehayv-1998/system-design/actions/workflows/ci.yml/badge.svg)](https://github.com/snehayv-1998/system-design/actions/workflows/ci.yml)

Hands-on, runnable demos for learning system design concepts. Each example focuses on the trade-offs behind a design, not just the diagram.

## Demos

| Demo | Concepts | Run |
|---|---|---|
| [Read scaling](read-scaling-demo/) | Indexes, keyset pagination, connection pools, read replicas, caching, denormalization, feed fan-out, sharding | `cd read-scaling-demo && mvn package && java -jar target/read-scaling-demo-1.0.0.jar` |
| [GraphQL with Java](graphql-java-demo/) | Spring for GraphQL, queries, mutations, DataLoader batching, N+1, WebSocket chat | `cd graphql-java-demo && mvn spring-boot:run` |

## Read scaling overview

The read-scaling demo walks through an evolution from optimizing a query to distributing read load:

```mermaid
flowchart LR
    Client --> App
    App --> LocalCache
    LocalCache -->|miss| SharedCache
    SharedCache -->|miss| ReadRouter
    ReadRouter --> ReplicaA
    ReadRouter --> ReplicaB
    App -->|writes| Primary
    Primary -. replication lag .-> ReplicaA
    Primary -. replication lag .-> ReplicaB
```

It also demonstrates consistency safeguards for asynchronous replication, cache stampede/hot-key/penetration defenses, precomputed read models, fan-out strategies, and shard routing.

## Quick start

Requirements: Java 17+ and Maven 3.8+.

```bash
git clone https://github.com/snehayv-1998/system-design.git
cd system-design/read-scaling-demo
mvn test
mvn package
java -jar target/read-scaling-demo-1.0.0.jar
```

The read-scaling examples are local in-memory simulations; they do not require a database, Redis, or cloud account. The GraphQL demo uses an in-memory H2 database. These projects illustrate behavior and trade-offs, not production performance benchmarks. See each demo's README for details and limitations.
