# GraphQL with Java

A beginner-friendly Spring Boot GraphQL project with an in-memory H2 database, GraphiQL, a STOMP WebSocket chat, and a DataLoader N+1 example.

## Stack

- Java 17+
- Spring Boot and Spring for GraphQL
- Spring Data JPA with H2
- DataLoader for batching and request-scoped caching

## Run

```bash
cd graphql-java-demo
mvn spring-boot:run
```

Open GraphiQL: http://localhost:8080/graphiql

## Example query

```graphql
query {
  books {
    id
    title
    author {
      id
      name
    }
    year
  }
}
```

## Example mutation

```graphql
mutation {
  createBook(input: {title: "Clean Code", author: "Robert C. Martin", year: 2008}) {
    id
    title
  }
}
```

## N+1 GraphQL example

Unsafe query (one author lookup for every returned book):

```graphql
query {
  books {
    title
    authorUnsafe { name }
  }
}
```

The application log should show a separate author lookup for each book.

Solved with DataLoader — one batched author lookup for all books:

```graphql
query {
  books {
    title
    author { name }
  }
}
```

The application log shows one `DataLoader author batch` and one SQL `IN (...)` query.

## DataLoader example

The `author` field uses DataLoader:

```graphql
query {
  books {
    title
    authorDataLoader { name }
  }
}
```

`AuthorDataLoaderConfig` registers the `authors` loader. Spring GraphQL batches all `authors.load(id)` calls within a GraphQL request and invokes the repository lookup once. `authorDataLoader` is an explicit alias for the same loader-backed resolver.

## Simple WebSocket chat

Start the application, then open:

http://localhost:8080/chat.html

The browser connects to `/ws`, sends messages to `/app/chat`, and receives broadcasts from `/topic/messages`.

## Run tests

```bash
mvn test
```
