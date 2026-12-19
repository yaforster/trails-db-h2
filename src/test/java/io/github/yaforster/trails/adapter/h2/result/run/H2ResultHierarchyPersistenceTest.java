package io.github.yaforster.trails.adapter.h2.result.run;

import io.github.yaforster.trails.adapter.h2.application.ApplicationEntity;
import io.github.yaforster.trails.adapter.h2.stage.StageEntity;
import io.github.yaforster.trails.adapter.h2.tag.TagEntity;
import io.github.yaforster.trails.app.services.ActionResultQueryService;
import io.github.yaforster.trails.app.services.ActionResultScreenshotQueryService;
import io.github.yaforster.trails.app.services.ArtifactQueryService;
import io.github.yaforster.trails.app.services.TestPathResultQueryService;
import io.github.yaforster.trails.app.services.TestRunResultDatabaseService;
import io.github.yaforster.trails.app.services.TestSetResultQueryService;
import io.github.yaforster.trails.core.data.ResultIndicator;
import io.github.yaforster.trails.core.data.TagFilter;
import io.github.yaforster.trails.core.data.TagMatchMode;
import io.github.yaforster.trails.core.persisted.PersistedActionResult;
import io.github.yaforster.trails.core.test.Browser;
import io.github.yaforster.trails.core.test.FileData;
import io.github.yaforster.trails.core.test.TestCaseResult;
import io.github.yaforster.trails.core.test.TestPathResult;
import io.github.yaforster.trails.core.test.TestRunResult;
import io.github.yaforster.trails.core.test.TestSetResult;
import io.github.yaforster.trails.core.test.result.Success;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@TestPropertySource(properties = {"spring.datasource.url=jdbc:h2:mem:h2-result-hierarchy;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=validate"})
class H2ResultHierarchyPersistenceTest {

    @Autowired
    private TestRunResultDatabaseService runs;
    @Autowired
    private TestSetResultQueryService sets;
    @Autowired
    private TestPathResultQueryService paths;
    @Autowired
    private ActionResultQueryService actions;
    @Autowired
    private ActionResultScreenshotQueryService screenshots;
    @Autowired
    private ArtifactQueryService artifacts;
    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate database;

    @Test
    @DisplayName("A run loaded by reference retains its tag snapshot")
    void shouldReloadTagSnapshotByReference() {
        TaggedRunContext context = transactions.execute(status -> {
            ApplicationEntity application = new ApplicationEntity().setLabel("tagged application");
            entityManager.persist(application);
            StageEntity stage = new StageEntity().setApplicationId(application.getId())
                                                 .setLabel("tagged stage")
                                                 .setUrl("https://example.com");
            entityManager.persist(stage);
            TagEntity tag = new TagEntity().setLabel("regression-shouldReloadTagSnapshotByReference")
                                           .setNormalizedLabel("regression-shouldReloadTagSnapshotByReference");
            entityManager.persist(tag);
            return new TaggedRunContext(application.getId(), stage.getId(), tag.getId());
        });
        Timestamp timestamp = Timestamp.valueOf("2026-01-01 00:00:00");
        TestRunResult tagged = new TestRunResult(List.of(), timestamp, ResultIndicator.SUCCESS, context.applicationId(),
                context.stageId(), 3L, "tagged run", List.of(context.tagId()));
        Long runId = transactions.execute(status -> {
            Long id = runs.storeTestRunResult(tagged)
                          .id();
            entityManager.flush();
            entityManager.clear();
            return id;
        });
        var result = runs.getTestRunResult(new TestRunResultDatabaseService.TestRunReference(runId))
                         .orElseThrow();

        assertThat(result.tagIds()).containsExactly(context.tagId());
    }

    @Test
    @DisplayName("A run loaded by application and stage retains its tag snapshot")
    void shouldReloadTagSnapshotByDetails() {
        TaggedRunContext context = transactions.execute(status -> {
            ApplicationEntity application = new ApplicationEntity().setLabel("tagged application");
            entityManager.persist(application);
            StageEntity stage = new StageEntity().setApplicationId(application.getId())
                                                 .setLabel("tagged stage")
                                                 .setUrl("https://example.com");
            entityManager.persist(stage);
            TagEntity tag = new TagEntity().setLabel("regression-shouldReloadTagSnapshotByDetails")
                                           .setNormalizedLabel("regression-shouldReloadTagSnapshotByDetails");
            entityManager.persist(tag);
            return new TaggedRunContext(application.getId(), stage.getId(), tag.getId());
        });
        Timestamp timestamp = Timestamp.valueOf("2026-01-01 00:00:00");
        TestRunResult tagged = new TestRunResult(List.of(), timestamp, ResultIndicator.SUCCESS, context.applicationId(),
                context.stageId(), 3L, "tagged run", List.of(context.tagId()));
        Long runId = transactions.execute(status -> {
            Long id = runs.storeTestRunResult(tagged)
                          .id();
            entityManager.flush();
            entityManager.clear();
            return id;
        });
        var details = new TestRunResultDatabaseService.TestRunResultDetails(context.applicationId(), context.stageId(),
                runId);
        var result = runs.getTestRunResult(details)
                         .orElseThrow();

        assertThat(result.tagIds()).containsExactly(context.tagId());
    }

    @Test
    @DisplayName("An unfiltered run page retains tag snapshots")
    void shouldReloadTagSnapshotInUnfilteredPage() {
        TaggedRunContext context = transactions.execute(status -> {
            ApplicationEntity application = new ApplicationEntity().setLabel("tagged application");
            entityManager.persist(application);
            StageEntity stage = new StageEntity().setApplicationId(application.getId())
                                                 .setLabel("tagged stage")
                                                 .setUrl("https://example.com");
            entityManager.persist(stage);
            TagEntity tag = new TagEntity().setLabel("regression-shouldReloadTagSnapshotInUnfilteredPage")
                                           .setNormalizedLabel("regression-shouldReloadTagSnapshotInUnfilteredPage");
            entityManager.persist(tag);
            return new TaggedRunContext(application.getId(), stage.getId(), tag.getId());
        });
        Timestamp timestamp = Timestamp.valueOf("2026-01-01 00:00:00");
        TestRunResult tagged = new TestRunResult(List.of(), timestamp, ResultIndicator.SUCCESS, context.applicationId(),
                context.stageId(), 3L, "tagged run", List.of(context.tagId()));
        Long runId = transactions.execute(status -> {
            Long id = runs.storeTestRunResult(tagged)
                          .id();
            entityManager.flush();
            entityManager.clear();
            return id;
        });
        var query = new TestRunResultDatabaseService.TestRunPage(context.applicationId(), context.stageId(), 0, 10,
                TagFilter.none());
        var page = runs.listTestRuns(query)
                       .orElseThrow();

        assertThat(page.items()).singleElement()
                                .satisfies(run -> assertThat(run.tagIds()).containsExactly(context.tagId()));
    }

    @Test
    @DisplayName("A run page matching any tag retains tag snapshots")
    void shouldReloadTagSnapshotInAnyMatchPage() {
        TaggedRunContext context = transactions.execute(status -> {
            ApplicationEntity application = new ApplicationEntity().setLabel("tagged application");
            entityManager.persist(application);
            StageEntity stage = new StageEntity().setApplicationId(application.getId())
                                                 .setLabel("tagged stage")
                                                 .setUrl("https://example.com");
            entityManager.persist(stage);
            TagEntity tag = new TagEntity().setLabel("regression-shouldReloadTagSnapshotInAnyMatchPage")
                                           .setNormalizedLabel("regression-shouldReloadTagSnapshotInAnyMatchPage");
            entityManager.persist(tag);
            return new TaggedRunContext(application.getId(), stage.getId(), tag.getId());
        });
        Timestamp timestamp = Timestamp.valueOf("2026-01-01 00:00:00");
        TestRunResult tagged = new TestRunResult(List.of(), timestamp, ResultIndicator.SUCCESS, context.applicationId(),
                context.stageId(), 3L, "tagged run", List.of(context.tagId()));
        Long runId = transactions.execute(status -> {
            Long id = runs.storeTestRunResult(tagged)
                          .id();
            entityManager.flush();
            entityManager.clear();
            return id;
        });
        TagFilter filter = new TagFilter(List.of(context.tagId()), TagMatchMode.ANY);
        var query = new TestRunResultDatabaseService.TestRunPage(context.applicationId(), context.stageId(), 0, 10,
                filter);
        var page = runs.listTestRuns(query)
                       .orElseThrow();

        assertThat(page.items()).singleElement()
                                .satisfies(run -> assertThat(run.tagIds()).containsExactly(context.tagId()));
    }

    @Test
    @DisplayName("A run page matching all tags retains tag snapshots")
    void shouldReloadTagSnapshotInAllMatchPage() {
        TaggedRunContext context = transactions.execute(status -> {
            ApplicationEntity application = new ApplicationEntity().setLabel("tagged application");
            entityManager.persist(application);
            StageEntity stage = new StageEntity().setApplicationId(application.getId())
                                                 .setLabel("tagged stage")
                                                 .setUrl("https://example.com");
            entityManager.persist(stage);
            TagEntity tag = new TagEntity().setLabel("regression-shouldReloadTagSnapshotInAllMatchPage")
                                           .setNormalizedLabel("regression-shouldReloadTagSnapshotInAllMatchPage");
            entityManager.persist(tag);
            return new TaggedRunContext(application.getId(), stage.getId(), tag.getId());
        });
        Timestamp timestamp = Timestamp.valueOf("2026-01-01 00:00:00");
        TestRunResult tagged = new TestRunResult(List.of(), timestamp, ResultIndicator.SUCCESS, context.applicationId(),
                context.stageId(), 3L, "tagged run", List.of(context.tagId()));
        Long runId = transactions.execute(status -> {
            Long id = runs.storeTestRunResult(tagged)
                          .id();
            entityManager.flush();
            entityManager.clear();
            return id;
        });
        TagFilter filter = new TagFilter(List.of(context.tagId()), TagMatchMode.ALL);
        var query = new TestRunResultDatabaseService.TestRunPage(context.applicationId(), context.stageId(), 0, 10,
                filter);
        var page = runs.listTestRuns(query)
                       .orElseThrow();

        assertThat(page.items()).singleElement()
                                .satisfies(run -> assertThat(run.tagIds()).containsExactly(context.tagId()));
    }

    private record TaggedRunContext(Long applicationId, Long stageId, Long tagId) {
    }

    @Test
    @DisplayName("A committed run retains its label")
    void shouldReloadRunLabelAfterCommit() {
        Timestamp timestamp = Timestamp.valueOf("2026-01-01 00:00:00");
        Success first = Success.builder()
                               .actionID(11L)
                               .label("first")
                               .resultMessage("ok")
                               .base64Screenshot(Base64.getEncoder()
                                                       .encodeToString(new byte[]{0, (byte) 0xff, 42}))
                               .build();
        Success second = Success.builder()
                                .actionID(22L)
                                .label("second")
                                .resultMessage("ok")
                                .build();
        TestPathResult path = new TestPathResult(List.of(first, second),
                List.of(new FileData(new byte[]{0, (byte) 0xfe, 12}, "proof.bin")));
        TestCaseResult testCase = new TestCaseResult(timestamp, Browser.CHROME, List.of(path));
        TestSetResult set = new TestSetResult(testCase, 1, Browser.CHROME, "hierarchy");
        TestRunResult result = new TestRunResult(List.of(set), timestamp, ResultIndicator.SUCCESS, 1L, 2L, 3L,
                "hierarchy");
        Long runId = transactions.execute(status -> {
            Long id = runs.storeTestRunResult(result)
                          .id();
            entityManager.flush();
            entityManager.clear();
            return id;
        });

        assertThat(runs.getTestRunResult(new TestRunResultDatabaseService.TestRunReference(runId))
                       .orElseThrow()
                       .label()).isEqualTo("hierarchy");
    }

    @Test
    @DisplayName("A committed test set retains its plan label")
    void shouldReloadSetLabelAfterCommit() {
        Timestamp timestamp = Timestamp.valueOf("2026-01-01 00:00:00");
        Success first = Success.builder()
                               .actionID(11L)
                               .label("first")
                               .resultMessage("ok")
                               .base64Screenshot(Base64.getEncoder()
                                                       .encodeToString(new byte[]{0, (byte) 0xff, 42}))
                               .build();
        Success second = Success.builder()
                                .actionID(22L)
                                .label("second")
                                .resultMessage("ok")
                                .build();
        TestPathResult path = new TestPathResult(List.of(first, second),
                List.of(new FileData(new byte[]{0, (byte) 0xfe, 12}, "proof.bin")));
        TestCaseResult testCase = new TestCaseResult(timestamp, Browser.CHROME, List.of(path));
        TestSetResult set = new TestSetResult(testCase, 1, Browser.CHROME, "hierarchy");
        TestRunResult result = new TestRunResult(List.of(set), timestamp, ResultIndicator.SUCCESS, 1L, 2L, 3L,
                "hierarchy");
        Long runId = transactions.execute(status -> {
            Long id = runs.storeTestRunResult(result)
                          .id();
            entityManager.flush();
            entityManager.clear();
            return id;
        });

        Long setId = database.queryForObject("select id from test_set_result_entity where test_run_id = ?", Long.class,
                runId);

        assertThat(sets.getTestSetResult(setId)
                       .orElseThrow()
                       .testPlanLabel()).isEqualTo("hierarchy");
    }

    @Test
    @DisplayName("A committed test path retains its generated label")
    void shouldReloadPathLabelAfterCommit() {
        Timestamp timestamp = Timestamp.valueOf("2026-01-01 00:00:00");
        Success first = Success.builder()
                               .actionID(11L)
                               .label("first")
                               .resultMessage("ok")
                               .base64Screenshot(Base64.getEncoder()
                                                       .encodeToString(new byte[]{0, (byte) 0xff, 42}))
                               .build();
        Success second = Success.builder()
                                .actionID(22L)
                                .label("second")
                                .resultMessage("ok")
                                .build();
        TestPathResult path = new TestPathResult(List.of(first, second),
                List.of(new FileData(new byte[]{0, (byte) 0xfe, 12}, "proof.bin")));
        TestCaseResult testCase = new TestCaseResult(timestamp, Browser.CHROME, List.of(path));
        TestSetResult set = new TestSetResult(testCase, 1, Browser.CHROME, "hierarchy");
        TestRunResult result = new TestRunResult(List.of(set), timestamp, ResultIndicator.SUCCESS, 1L, 2L, 3L,
                "hierarchy");
        Long runId = transactions.execute(status -> {
            Long id = runs.storeTestRunResult(result)
                          .id();
            entityManager.flush();
            entityManager.clear();
            return id;
        });

        Long setId = database.queryForObject("select id from test_set_result_entity where test_run_id = ?", Long.class,
                runId);
        Long pathId = database.queryForObject("select id from test_path_result_entity where test_set_result_id = ?",
                Long.class, setId);

        assertThat(paths.getPathResult(pathId)
                        .orElseThrow()
                        .pathLabel()).isEqualTo("Path 1");
    }

    @Test
    @DisplayName("Committed actions retain their labels and execution order")
    void shouldReloadActionsInOrderAfterCommit() {
        Timestamp timestamp = Timestamp.valueOf("2026-01-01 00:00:00");
        Success first = Success.builder()
                               .actionID(11L)
                               .label("first")
                               .resultMessage("ok")
                               .base64Screenshot(Base64.getEncoder()
                                                       .encodeToString(new byte[]{0, (byte) 0xff, 42}))
                               .build();
        Success second = Success.builder()
                                .actionID(22L)
                                .label("second")
                                .resultMessage("ok")
                                .build();
        TestPathResult path = new TestPathResult(List.of(first, second),
                List.of(new FileData(new byte[]{0, (byte) 0xfe, 12}, "proof.bin")));
        TestCaseResult testCase = new TestCaseResult(timestamp, Browser.CHROME, List.of(path));
        TestSetResult set = new TestSetResult(testCase, 1, Browser.CHROME, "hierarchy");
        TestRunResult result = new TestRunResult(List.of(set), timestamp, ResultIndicator.SUCCESS, 1L, 2L, 3L,
                "hierarchy");
        Long runId = transactions.execute(status -> {
            Long id = runs.storeTestRunResult(result)
                          .id();
            entityManager.flush();
            entityManager.clear();
            return id;
        });

        Long setId = database.queryForObject("select id from test_set_result_entity where test_run_id = ?", Long.class,
                runId);
        Long pathId = database.queryForObject("select id from test_path_result_entity where test_set_result_id = ?",
                Long.class, setId);
        List<PersistedActionResult> reloaded = actions.listActionResultChain(pathId)
                                                      .orElseThrow();

        assertThat(reloaded).extracting(PersistedActionResult::label)
                            .containsExactly("first", "second");
    }

    @Test
    @DisplayName("Committed actions retain their IDs in execution order")
    void shouldReloadActionIdsInOrderAfterCommit() {
        Timestamp timestamp = Timestamp.valueOf("2026-01-01 00:00:00");
        Success first = Success.builder()
                               .actionID(11L)
                               .label("first")
                               .resultMessage("ok")
                               .base64Screenshot(Base64.getEncoder()
                                                       .encodeToString(new byte[]{0, (byte) 0xff, 42}))
                               .build();
        Success second = Success.builder()
                                .actionID(22L)
                                .label("second")
                                .resultMessage("ok")
                                .build();
        TestPathResult path = new TestPathResult(List.of(first, second),
                List.of(new FileData(new byte[]{0, (byte) 0xfe, 12}, "proof.bin")));
        TestCaseResult testCase = new TestCaseResult(timestamp, Browser.CHROME, List.of(path));
        TestSetResult set = new TestSetResult(testCase, 1, Browser.CHROME, "hierarchy");
        TestRunResult result = new TestRunResult(List.of(set), timestamp, ResultIndicator.SUCCESS, 1L, 2L, 3L,
                "hierarchy");
        Long runId = transactions.execute(status -> {
            Long id = runs.storeTestRunResult(result)
                          .id();
            entityManager.flush();
            entityManager.clear();
            return id;
        });

        Long setId = database.queryForObject("select id from test_set_result_entity where test_run_id = ?", Long.class,
                runId);
        Long pathId = database.queryForObject("select id from test_path_result_entity where test_set_result_id = ?",
                Long.class, setId);
        List<PersistedActionResult> reloaded = actions.listActionResultChain(pathId)
                                                      .orElseThrow();

        assertThat(reloaded).extracting(PersistedActionResult::actionId)
                            .containsExactly(11L, 22L);
    }

    @Test
    @DisplayName("A committed action retains its screenshot bytes")
    void shouldReloadScreenshotBytesAfterCommit() {
        Timestamp timestamp = Timestamp.valueOf("2026-01-01 00:00:00");
        Success first = Success.builder()
                               .actionID(11L)
                               .label("first")
                               .resultMessage("ok")
                               .base64Screenshot(Base64.getEncoder()
                                                       .encodeToString(new byte[]{0, (byte) 0xff, 42}))
                               .build();
        Success second = Success.builder()
                                .actionID(22L)
                                .label("second")
                                .resultMessage("ok")
                                .build();
        TestPathResult path = new TestPathResult(List.of(first, second),
                List.of(new FileData(new byte[]{0, (byte) 0xfe, 12}, "proof.bin")));
        TestCaseResult testCase = new TestCaseResult(timestamp, Browser.CHROME, List.of(path));
        TestSetResult set = new TestSetResult(testCase, 1, Browser.CHROME, "binary-hierarchy");
        TestRunResult result = new TestRunResult(List.of(set), timestamp, ResultIndicator.SUCCESS, 1L, 2L, 3L,
                "binary-hierarchy");
        Long runId = transactions.execute(status -> {
            Long id = runs.storeTestRunResult(result)
                          .id();
            entityManager.flush();
            entityManager.clear();
            return id;
        });
        Long setId = database.queryForObject("select id from test_set_result_entity where test_run_id = ?", Long.class,
                runId);
        Long pathId = database.queryForObject("select id from test_path_result_entity where test_set_result_id = ?",
                Long.class, setId);
        Long actionId = actions.listActionResultChain(pathId)
                               .orElseThrow()
                               .getFirst()
                               .id();

        byte[] screenshot = screenshots.findInPath(
                new ActionResultScreenshotQueryService.PathActionScreenshot(pathId, actionId))
                                       .orElseThrow()
                                       .content();
        assertThat(screenshot).containsExactly(0, (byte) 0xff, 42);

    }

    @Test
    @DisplayName("A committed path retains its downloaded file bytes")
    void shouldReloadDownloadedBytesAfterCommit() {
        Timestamp timestamp = Timestamp.valueOf("2026-01-01 00:00:00");
        Success first = Success.builder()
                               .actionID(11L)
                               .label("first")
                               .resultMessage("ok")
                               .base64Screenshot(Base64.getEncoder()
                                                       .encodeToString(new byte[]{0, (byte) 0xff, 42}))
                               .build();
        Success second = Success.builder()
                                .actionID(22L)
                                .label("second")
                                .resultMessage("ok")
                                .build();
        TestPathResult path = new TestPathResult(List.of(first, second),
                List.of(new FileData(new byte[]{0, (byte) 0xfe, 12}, "proof.bin")));
        TestCaseResult testCase = new TestCaseResult(timestamp, Browser.CHROME, List.of(path));
        TestSetResult set = new TestSetResult(testCase, 1, Browser.CHROME, "binary-hierarchy");
        TestRunResult result = new TestRunResult(List.of(set), timestamp, ResultIndicator.SUCCESS, 1L, 2L, 3L,
                "binary-hierarchy");
        Long runId = transactions.execute(status -> {
            Long id = runs.storeTestRunResult(result)
                          .id();
            entityManager.flush();
            entityManager.clear();
            return id;
        });
        Long setId = database.queryForObject("select id from test_set_result_entity where test_run_id = ?", Long.class,
                runId);
        Long pathId = database.queryForObject("select id from test_path_result_entity where test_set_result_id = ?",
                Long.class, setId);
        Long fileId = database.queryForObject("select id from downloaded_file_entity where test_path_result_id = ?",
                Long.class, pathId);

        byte[] download = artifacts.findArtifactInPath(new ArtifactQueryService.PathArtifact(pathId, fileId))
                                   .orElseThrow()
                                   .content();

        assertThat(download).containsExactly(0, (byte) 0xfe, 12);

    }

    @Test
    @DisplayName("Should Roll Back Every Result Table when Downloaded File Violates Schema Constraint")
    void shouldRollBackEveryResultTable_whenDownloadedFileViolatesSchemaConstraint() {
        List<Long> before = List.of(database.queryForObject("select count(*) from test_run_result_entity", Long.class),
                database.queryForObject("select count(*) from test_set_result_entity", Long.class),
                database.queryForObject("select count(*) from test_case_result_entity", Long.class),
                database.queryForObject("select count(*) from test_path_result_entity", Long.class),
                database.queryForObject("select count(*) from result_entity", Long.class),
                database.queryForObject("select count(*) from result_screenshot_entity", Long.class),
                database.queryForObject("select count(*) from downloaded_file_entity", Long.class));
        Timestamp timestamp = Timestamp.valueOf("2026-01-01 00:00:00");
        Success first = Success.builder()
                               .actionID(11L)
                               .label("first")
                               .resultMessage("ok")
                               .base64Screenshot(Base64.getEncoder()
                                                       .encodeToString(new byte[]{0, (byte) 0xff, 42}))
                               .build();
        Success second = Success.builder()
                                .actionID(22L)
                                .label("second")
                                .resultMessage("ok")
                                .build();
        TestPathResult path = new TestPathResult(List.of(first, second),
                List.of(new FileData(new byte[]{0, (byte) 0xfe, 12}, "x".repeat(300))));
        TestCaseResult testCase = new TestCaseResult(timestamp, Browser.CHROME, List.of(path));
        TestSetResult set = new TestSetResult(testCase, 1, Browser.CHROME, "rollback");
        TestRunResult result = new TestRunResult(List.of(set), timestamp, ResultIndicator.SUCCESS, 1L, 2L, 3L,
                "rollback");

        assertThatThrownBy(() -> transactions.execute(status -> {
            runs.storeTestRunResult(result);
            entityManager.flush();
            return null;
        })).isInstanceOf(Exception.class);
        assertThat(List.of(database.queryForObject("select count(*) from test_run_result_entity", Long.class),
                database.queryForObject("select count(*) from test_set_result_entity", Long.class),
                database.queryForObject("select count(*) from test_case_result_entity", Long.class),
                database.queryForObject("select count(*) from test_path_result_entity", Long.class),
                database.queryForObject("select count(*) from result_entity", Long.class),
                database.queryForObject("select count(*) from result_screenshot_entity", Long.class),
                database.queryForObject("select count(*) from downloaded_file_entity", Long.class))).isEqualTo(before);
    }

}
