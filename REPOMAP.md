# Trails H2 adapter repository map

```text
trails-db-h2/
|-- pom.xml                         Independent artifact and Maven release configuration
|-- format/java-formatter.xml       SDK-aligned Spotless rules
|-- src/main/java/.../adapter/h2/   Owned entities, repositories, mappers, services, registration
|-- src/main/resources/db/changelog/ Native H2 Liquibase baseline and master
|-- src/main/resources/META-INF/spring/ Boot auto-configuration discovery
|-- src/test/java/.../adapter/h2/   Mapping, native persistence and lifecycle tests
|-- README.md                       Local and remote H2 datasource guidance
`-- REPOMAP.md                      This map
```

The SDK is the only Trails dependency; the MySQL adapter is not part of this build.
