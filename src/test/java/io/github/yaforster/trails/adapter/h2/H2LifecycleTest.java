package io.github.yaforster.trails.adapter.h2;

import io.github.yaforster.trails.app.services.ApplicationDatabaseService;
import io.github.yaforster.trails.core.definition.ApplicationDefinition;
import org.h2.tools.Server;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class H2LifecycleTest {

    @TempDir
    Path directory;

    @Test
    void shouldRetainApplicationsAndLiquibaseHistory_whenFileDatabaseReopens() {
        String url = "jdbc:h2:file:" + directory.resolve("trails")
                                                .toAbsolutePath();
        try (ConfigurableApplicationContext first = start(url)) {
            first.getBean(ApplicationDatabaseService.class)
                 .storeApplication(new ApplicationDefinition("retained"));
        }

        try (ConfigurableApplicationContext reopened = start(url)) {
            assertThat(reopened.getBean(ApplicationDatabaseService.class)
                               .existsByLabel("retained")).isTrue();
            assertThat(reopened.getBean(JdbcTemplate.class)
                               .queryForObject("select count(*) from databasechangelog", Integer.class)).isEqualTo(59);
        }
    }

    @Test
    void shouldLoseApplications_whenMemoryDatabaseCloses() {
        String url = "jdbc:h2:mem:ephemeral-lifecycle";
        try (ConfigurableApplicationContext first = start(url)) {
            first.getBean(ApplicationDatabaseService.class)
                 .storeApplication(new ApplicationDefinition("ephemeral"));
        }

        try (ConfigurableApplicationContext reopened = start(url)) {
            assertThat(reopened.getBean(ApplicationDatabaseService.class)
                               .existsByLabel("ephemeral")).isFalse();
        }
    }

    @Test
    void shouldFailStartup_whenDatabaseFileIsMissingAndCreationDisabled() {
        String url = "jdbc:h2:file:" + directory.resolve("missing-parent")
                                                .resolve("trails")
                                                .toAbsolutePath()
                + ";IFEXISTS=TRUE";

        assertThatThrownBy(() -> start(url)).isInstanceOf(Exception.class);
    }

    @Test
    void shouldFailStartup_whenExistingFileSchemaHasLostAnEntityTable() {
        String url = "jdbc:h2:file:" + directory.resolve("damaged")
                                                .toAbsolutePath();
        try (ConfigurableApplicationContext first = start(url)) {
            first.getBean(JdbcTemplate.class)
                 .execute("drop table application_entity");
        }

        assertThatThrownBy(() -> start(url)).hasStackTraceContaining("Schema validation: missing table")
                                            .hasStackTraceContaining("application_entity");
    }

    @Test
    void shouldPersistApplications_whenConnectedToRemoteH2Server() throws Exception {
        Server server = Server.createTcpServer("-tcpPort", "0", "-ifNotExists")
                              .start();
        try {
            String url = "jdbc:h2:tcp://localhost:" + server.getPort() + "/mem:remote-lifecycle";
            try (ConfigurableApplicationContext application = start(url)) {
                ApplicationDatabaseService database = application.getBean(ApplicationDatabaseService.class);
                database.storeApplication(new ApplicationDefinition("remote"));
                assertThat(database.existsByLabel("remote")).isTrue();
                Integer appliedChanges = application.getBean(JdbcTemplate.class)
                                                    .queryForObject("select count(*) from databasechangelog",
                                                            Integer.class);
                assertThat(appliedChanges).isEqualTo(59);
            }
        } finally {
            server.stop();
        }
    }

    @Test
    void shouldRejectNonH2JdbcUrl_beforeOpeningDatabase() {
        assertThatThrownBy(() -> start("jdbc:mysql://localhost/trails")).hasMessageContaining("an H2 JDBC URL");
    }

    @Test
    void shouldRejectImplicitMemoryDatabase_whenDatasourceUrlIsMissing() {
        assertThatThrownBy(() -> start("")).hasMessageContaining("Configure spring.datasource.url");
    }

    private ConfigurableApplicationContext start(String url) {
        return new SpringApplicationBuilder(H2TestApplication.class).web(WebApplicationType.NONE)
                                                                    .properties("spring.datasource.url=" + url,
                                                                            "spring.datasource.username=sa",
                                                                            "spring.datasource.password=",
                                                                            "spring.datasource.driver-class-name=org.h2.Driver",
                                                                            "spring.jpa.hibernate.ddl-auto=validate")
                                                                    .run();
    }

}
