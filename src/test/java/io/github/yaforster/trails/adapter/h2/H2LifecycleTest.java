package io.github.yaforster.trails.adapter.h2;

import io.github.yaforster.trails.app.services.ApplicationDatabaseService;
import io.github.yaforster.trails.core.definition.ApplicationDefinition;
import org.h2.tools.Server;
import org.junit.jupiter.api.DisplayName;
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
    @DisplayName("Should Retain Applications And Liquibase History when File Database Reopens")
    void shouldRetainApplicationsAndLiquibaseHistory_whenFileDatabaseReopens() {
        String url = "jdbc:h2:file:" + directory.resolve("trails")
                                                .toAbsolutePath();
        SpringApplicationBuilder application = new SpringApplicationBuilder(
                H2TestApplication.class).web(WebApplicationType.NONE)
                                        .properties("spring.datasource.url=" + url, "spring.datasource.username=sa",
                                                "spring.datasource.password=",
                                                "spring.datasource.driver-class-name=org.h2.Driver",
                                                "spring.jpa.hibernate.ddl-auto=validate");
        try (ConfigurableApplicationContext first = application.run()) {
            first.getBean(ApplicationDatabaseService.class)
                 .storeApplication(new ApplicationDefinition("retained"));
        }

        SpringApplicationBuilder reopenedApplication = new SpringApplicationBuilder(
                H2TestApplication.class).web(WebApplicationType.NONE)
                                        .properties("spring.datasource.url=" + url, "spring.datasource.username=sa",
                                                "spring.datasource.password=",
                                                "spring.datasource.driver-class-name=org.h2.Driver",
                                                "spring.jpa.hibernate.ddl-auto=validate");
        try (ConfigurableApplicationContext reopened = reopenedApplication.run()) {
            assertThat(reopened.getBean(ApplicationDatabaseService.class)
                               .existsByLabel("retained")).isTrue();
            assertThat(reopened.getBean(JdbcTemplate.class)
                               .queryForObject("select count(*) from databasechangelog", Integer.class)).isEqualTo(60);
        }
    }

    @Test
    @DisplayName("Should Lose Applications when Memory Database Closes")
    void shouldLoseApplications_whenMemoryDatabaseCloses() {
        String url = "jdbc:h2:mem:ephemeral-lifecycle";
        SpringApplicationBuilder application = new SpringApplicationBuilder(
                H2TestApplication.class).web(WebApplicationType.NONE)
                                        .properties("spring.datasource.url=" + url, "spring.datasource.username=sa",
                                                "spring.datasource.password=",
                                                "spring.datasource.driver-class-name=org.h2.Driver",
                                                "spring.jpa.hibernate.ddl-auto=validate");
        try (ConfigurableApplicationContext first = application.run()) {
            first.getBean(ApplicationDatabaseService.class)
                 .storeApplication(new ApplicationDefinition("ephemeral"));
        }

        SpringApplicationBuilder reopenedApplication = new SpringApplicationBuilder(
                H2TestApplication.class).web(WebApplicationType.NONE)
                                        .properties("spring.datasource.url=" + url, "spring.datasource.username=sa",
                                                "spring.datasource.password=",
                                                "spring.datasource.driver-class-name=org.h2.Driver",
                                                "spring.jpa.hibernate.ddl-auto=validate");
        try (ConfigurableApplicationContext reopened = reopenedApplication.run()) {
            assertThat(reopened.getBean(ApplicationDatabaseService.class)
                               .existsByLabel("ephemeral")).isFalse();
        }
    }

    @Test
    @DisplayName("Should Fail Startup when Database File Is Missing And Creation Disabled")
    void shouldFailStartup_whenDatabaseFileIsMissingAndCreationDisabled() {
        String url = "jdbc:h2:file:" + directory.resolve("missing-parent")
                                                .resolve("trails")
                                                .toAbsolutePath()
                + ";IFEXISTS=TRUE";

        SpringApplicationBuilder application = new SpringApplicationBuilder(
                H2TestApplication.class).web(WebApplicationType.NONE)
                                        .properties("spring.datasource.url=" + url, "spring.datasource.username=sa",
                                                "spring.datasource.password=",
                                                "spring.datasource.driver-class-name=org.h2.Driver",
                                                "spring.jpa.hibernate.ddl-auto=validate");
        assertThatThrownBy(application::run).isInstanceOf(Exception.class);
    }

    @Test
    @DisplayName("Should Fail Startup when Existing File Schema Has Lost An Entity Table")
    void shouldFailStartup_whenExistingFileSchemaHasLostAnEntityTable() {
        String url = "jdbc:h2:file:" + directory.resolve("damaged")
                                                .toAbsolutePath();
        SpringApplicationBuilder application = new SpringApplicationBuilder(
                H2TestApplication.class).web(WebApplicationType.NONE)
                                        .properties("spring.datasource.url=" + url, "spring.datasource.username=sa",
                                                "spring.datasource.password=",
                                                "spring.datasource.driver-class-name=org.h2.Driver",
                                                "spring.jpa.hibernate.ddl-auto=validate");
        try (ConfigurableApplicationContext first = application.run()) {
            first.getBean(JdbcTemplate.class)
                 .execute("drop table application_entity");
        }

        SpringApplicationBuilder reopenedApplication = new SpringApplicationBuilder(
                H2TestApplication.class).web(WebApplicationType.NONE)
                                        .properties("spring.datasource.url=" + url, "spring.datasource.username=sa",
                                                "spring.datasource.password=",
                                                "spring.datasource.driver-class-name=org.h2.Driver",
                                                "spring.jpa.hibernate.ddl-auto=validate");
        assertThatThrownBy(reopenedApplication::run).hasStackTraceContaining("Schema validation: missing table")
                                                    .hasStackTraceContaining("application_entity");
    }

    @Test
    @DisplayName("Should Persist Applications when Connected To Remote H2 Server")
    void shouldPersistApplications_whenConnectedToRemoteH2Server() throws Exception {
        Server server = Server.createTcpServer("-tcpPort", "0", "-ifNotExists")
                              .start();
        try {
            String url = "jdbc:h2:tcp://localhost:" + server.getPort() + "/mem:remote-lifecycle";
            SpringApplicationBuilder builder = new SpringApplicationBuilder(
                    H2TestApplication.class).web(WebApplicationType.NONE)
                                            .properties("spring.datasource.url=" + url, "spring.datasource.username=sa",
                                                    "spring.datasource.password=",
                                                    "spring.datasource.driver-class-name=org.h2.Driver",
                                                    "spring.jpa.hibernate.ddl-auto=validate");
            try (ConfigurableApplicationContext application = builder.run()) {
                ApplicationDatabaseService database = application.getBean(ApplicationDatabaseService.class);
                database.storeApplication(new ApplicationDefinition("remote"));
                assertThat(database.existsByLabel("remote")).isTrue();
                Integer appliedChanges = application.getBean(JdbcTemplate.class)
                                                    .queryForObject("select count(*) from databasechangelog",
                                                            Integer.class);
                assertThat(appliedChanges).isEqualTo(60);
            }
        } finally {
            server.stop();
        }
    }

    @Test
    @DisplayName("Should Reject Non H2 Jdbc Url before Opening Database")
    void shouldRejectNonH2JdbcUrl_beforeOpeningDatabase() {
        SpringApplicationBuilder application = new SpringApplicationBuilder(
                H2TestApplication.class).web(WebApplicationType.NONE)
                                        .properties("spring.datasource.url=jdbc:mysql://localhost/trails",
                                                "spring.datasource.username=sa", "spring.datasource.password=",
                                                "spring.datasource.driver-class-name=org.h2.Driver",
                                                "spring.jpa.hibernate.ddl-auto=validate");
        assertThatThrownBy(application::run).hasMessageContaining("an H2 JDBC URL");
    }

    @Test
    @DisplayName("Should Reject Implicit Memory Database when Datasource Url Is Missing")
    void shouldRejectImplicitMemoryDatabase_whenDatasourceUrlIsMissing() {
        SpringApplicationBuilder application = new SpringApplicationBuilder(
                H2TestApplication.class).web(WebApplicationType.NONE)
                                        .properties("spring.datasource.url=", "spring.datasource.username=sa",
                                                "spring.datasource.password=",
                                                "spring.datasource.driver-class-name=org.h2.Driver",
                                                "spring.jpa.hibernate.ddl-auto=validate");
        assertThatThrownBy(application::run).hasMessageContaining("Configure spring.datasource.url");
    }

}
