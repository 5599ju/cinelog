package fr.uge.cinelog.embedding;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;


@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EmbeddingJobTest {

    private TestApp app;
    private EmbeddingRepository repository;

    @BeforeAll
    void start() {
        app = new TestApp("embeddingjob");
        Catalog.insert(app);
        repository = app.bean(EmbeddingRepository.class);
    }

    @AfterAll
    void stop() {
        app.close();
    }

    @BeforeEach
    void clean() {
        app.sql("delete from title_embedding");
    }

    private EmbeddingIndex emptyIndex() {
        return new EmbeddingIndex(app.bean(EmbeddingProperties.class));
    }

    @Test
    void runComputesEveryMissingVector() throws InterruptedException {
        var index = emptyIndex();

        new EmbeddingJob(app.bean(EmbeddingService.class), repository, index).run();

        assertAll(
                () -> assertEquals(0, repository.countTitlesWithoutEmbedding()),
                () -> assertEquals(4, index.size()));
    }

    @Test
    void loadIndexReadsTheSavedVectors() throws InterruptedException {
        new EmbeddingJob(app.bean(EmbeddingService.class), repository, emptyIndex()).run();
        var index = emptyIndex();

        new EmbeddingJob(app.bean(EmbeddingService.class), repository, index).loadIndex();

        assertEquals(4, index.size());
    }

    @Test
    void nullArgumentsThrow() {
        assertThrows(NullPointerException.class, () -> new EmbeddingJob(null, repository, emptyIndex()));
    }
}
