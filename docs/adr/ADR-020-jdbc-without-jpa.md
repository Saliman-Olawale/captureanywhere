# ADR-020: Access PostgreSQL with JdbcClient, without JPA

- **Status:** Accepted
- **Date:** 2026-12-29
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-40

## Context

CA-14 created the hub with Spring Data JPA. CA-40 is the first story that reads the database, and it used `JdbcClient`: no class uses JPA, but Hibernate still loads at each start. The hub takes about 99 seconds to start on Render free (ADR-013), and Salesforce waits 120 seconds at most (CA-96).

## Options

1. **Spring Data JPA (Hibernate).**
   - Pros: writes simple queries by itself; short code for screens that create and edit linked objects.
   - Cons: a JPA entity cannot be a Java record, so each domain object needs a second class and a conversion (ADR-002); `jsonb` columns need Hibernate annotations; slower start and more memory.
2. **`JdbcClient` and SQL.**
   - Pros: one class per repository; direct access to what PostgreSQL does best, such as `FOR UPDATE SKIP LOCKED` (ADR-015); lighter.
   - Cons: the SQL is written and maintained by hand, and an error only shows in a test.

## Decision

We choose **option 2**: `spring-boot-starter-jdbc` replaces `spring-boot-starter-data-jpa`.

- Values always go through parameters (`:eventId`), never into the text of the query.
- Each repository has an integration test on a real PostgreSQL.
- Transactions keep `@Transactional`: Spring manages them for JDBC too.

Measured on 29 December outside Render, median of five starts:

| | With JPA | Without JPA |
|---|---|---|
| Start | 5.1 s | 3.9 s |
| Memory | 272 MB | 223 MB |

## Consequences

- **Positive:** faster start, less memory, no second model to keep in sync.
- **Negative:** a new column means changing the SQL by hand.
- **Reversible:** only `adapters/out/persistence` knows how the data is read.
- **Follow-up:** compare the start time on Render before and after.

## References

- ADR-002 (hexagonal architecture), ADR-011 (storage, Flyway), ADR-013 (hosting), ADR-015 (delivery and retries).
- Spring Framework, Data access with JDBC: https://docs.spring.io/spring-framework/reference/data-access/jdbc.html
