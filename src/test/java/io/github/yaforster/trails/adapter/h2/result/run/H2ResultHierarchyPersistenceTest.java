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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.util.Arrays;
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
    void shouldReloadTagSnapshots_withoutAnOpenPersistenceContext() {
        TaggedRunContext context = transactions.execute(status -> {
            ApplicationEntity application = new ApplicationEntity().setLabel("tagged application");
            entityManager.persist(application);
            StageEntity stage = new StageEntity().setApplicationId(application.getId())
                                                 .setLabel("tagged stage")
                                                 .setUrl("https://example.com");
            entityManager.persist(stage);
            TagEntity tag = new TagEntity().setLabel("regression")
                                           .setNormalizedLabel("regression");
            entityManager.persist(tag);
            return new TaggedRunContext(application.getId(), stage.getId(), tag.getId());
        });
        TestRunResult base = result("tagged hierarchy", "proof.bin");
        TestRunResult tagged = new TestRunResult(base.testResults(), base.timestamp(), base.indicator(),
                context.applicationId(), context.stageId(), base.testPlanID(), base.label(), List.of(context.tagId()));
        Long runId = store(tagged);

        var byReference = runs.getTestRunResult(new TestRunResultDatabaseService.TestRunReference(runId))
                              .orElseThrow();
        var byDetails = runs.getTestRunResult(new TestRunResultDatabaseService.TestRunResultDetails(
                context.applicationId(), context.stageId(), runId))
                            .orElseThrow();
        assertThat(byReference.tagIds()).containsExactly(context.tagId());
        assertThat(byDetails.tagIds()).containsExactly(context.tagId());

        for (TagFilter filter : List.of(TagFilter.none(), new TagFilter(List.of(context.tagId()), TagMatchMode.ANY),
                new TagFilter(List.of(context.tagId()), TagMatchMode.ALL))) {
            var page = runs.listTestRuns(new TestRunResultDatabaseService.TestRunPage(context.applicationId(),
                    context.stageId(), 0, 10, filter))
                           .orElseThrow();
            assertThat(page.items()).singleElement()
                                    .satisfies(run -> assertThat(run.tagIds()).containsExactly(context.tagId()));
        }
    }

    private record TaggedRunContext(Long applicationId, Long stageId, Long tagId) {
    }

    @Test
    void shouldReloadStoredRunSetPathAndOrderedActionResults_afterCommit() {
        Long runId = store(result("hierarchy", "proof.bin"));

        Long setId = oneId("select id from test_set_result_entity where test_run_id = ?", runId);
        Long pathId = oneId("select id from test_path_result_entity where test_set_result_id = ?", setId);
        List<PersistedActionResult> reloaded = actions.listActionResultChain(pathId)
                                                      .orElseThrow();

        assertThat(List.of(runs.getTestRunResult(new TestRunResultDatabaseService.TestRunReference(runId))
                               .orElseThrow()
                               .label(),
                sets.getTestSetResult(setId)
                    .orElseThrow()
                    .testPlanLabel(),
                paths.getPathResult(pathId)
                     .orElseThrow()
                     .pathLabel(),
                reloaded.getFirst()
                        .label(),
                reloaded.getLast()
                        .label(),
                reloaded.getFirst()
                        .actionId(),
                reloaded.getLast()
                        .actionId())).containsExactly("hierarchy", "hierarchy", "Path 1", "first", "second", 11L, 22L);
    }

    @Test
    void shouldReloadActionScreenshotAndDownloadedFileBytes_afterCommit() {
        Long runId = store(result("binary-hierarchy", "proof.bin"));
        Long setId = oneId("select id from test_set_result_entity where test_run_id = ?", runId);
        Long pathId = oneId("select id from test_path_result_entity where test_set_result_id = ?", setId);
        Long actionId = actions.listActionResultChain(pathId)
                               .orElseThrow()
                               .getFirst()
                               .id();
        Long fileId = oneId("select id from downloaded_file_entity where test_path_result_id = ?", pathId);

        byte[] screenshot = screenshots.findInPath(
                new ActionResultScreenshotQueryService.PathActionScreenshot(pathId, actionId))
                                       .orElseThrow()
                                       .content();
        byte[] download = artifacts.findArtifactInPath(new ArtifactQueryService.PathArtifact(pathId, fileId))
                                   .orElseThrow()
                                   .content();

        assertThat(List.of(Arrays.toString(screenshot), Arrays.toString(download))).containsExactly("[0, -1, 42]",
                "[0, -2, 12]");
    }

    @Test
    void shouldRollBackEveryResultTable_whenDownloadedFileViolatesSchemaConstraint() {
        List<Long> before = resultRowCounts();
        TestRunResult result = result("rollback", "x".repeat(300));

        assertThatThrownBy(() -> store(result)).isInstanceOf(Exception.class);
        assertThat(resultRowCounts()).isEqualTo(before);
    }

    private Long store(TestRunResult result) {
        return transactions.execute(status -> {
            Long id = runs.storeTestRunResult(result)
                          .id();
            entityManager.flush();
            entityManager.clear();
            return id;
        });
    }

    private TestRunResult result(String label, String fileName) {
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
                List.of(new FileData(new byte[]{0, (byte) 0xfe, 12}, fileName)));
        TestCaseResult testCase = new TestCaseResult(timestamp, Browser.CHROME, List.of(path));
        TestSetResult set = new TestSetResult(testCase, 1, Browser.CHROME, label);
        return new TestRunResult(List.of(set), timestamp, ResultIndicator.SUCCESS, 1L, 2L, 3L, label);
    }

    private Long oneId(String sql, Long parentId) {
        return database.queryForObject(sql, Long.class, parentId);
    }

    private List<Long> resultRowCounts() {
        return List.of(count("test_run_result_entity"), count("test_set_result_entity"),
                count("test_case_result_entity"), count("test_path_result_entity"), count("result_entity"),
                count("result_screenshot_entity"), count("downloaded_file_entity"));
    }

    private Long count(String table) {
        return database.queryForObject("select count(*) from " + table, Long.class);
    }

}
