# Trails H2 Adapter

`io.github.yaforster:trails-db-h2` supplies the complete Trails persistence capability, including its Liquibase
schema. Use it with `trails-sdk` in a Spring Boot wrapper instead of `trails-db-mysql`; include only one persistence
adapter.

Configure the database with Spring Boot's standard datasource settings:

```yaml
spring:
  datasource:
    url: jdbc:h2:file:./data/trails
    username: sa
    password: ""
  jpa:
    hibernate:
      ddl-auto: validate
```

Set `spring.datasource.url` explicitly. Use `jdbc:h2:mem:trails` for in-memory storage or an H2 TCP/SSL URL to connect
to an externally managed server. Liquibase initializes an empty database; it does not migrate data from MySQL.
