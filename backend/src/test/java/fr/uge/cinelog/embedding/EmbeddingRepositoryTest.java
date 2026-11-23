package fr.uge.cinelog.embedding;

import static fr.uge.cinelog.Catalog.*;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import fr.uge.cinelog.embedding.model.Embedding;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.data.domain.Limit;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EmbeddingRepositoryTest {

    private TestApp app;
    private EmbeddingRepository repository;

    @BeforeAll
    void start() {
        app = new TestApp("embeddingrepository");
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

    private static Embedding embedding(long titleId) {
        return new Embedding(titleId, new float[] { 1, 0 });
    }

    @Test
    void titlesWithoutEmbeddingMostVotedFirst() {
        assertAll(
                () -> assertEquals(List.of(INCEPTION, INTERSTELLAR, DUNE, KINGDOM),
                        repository.findTitleIdsWithoutEmbedding(Limit.unlimited())),
                () -> assertEquals(4, repository.countTitlesWithoutEmbedding()));
    }

    @Test
    void titlesWithAnEmbeddingAreNoLongerListed() {
        repository.saveAll(List.of(embedding(INCEPTION), embedding(DUNE)));

        assertAll(
                () -> assertEquals(List.of(INTERSTELLAR), repository.findTitleIdsWithoutEmbedding(Limit.of(1))),
                () -> assertEquals(2, repository.countTitlesWithoutEmbedding()));
    }

    @Test
    void titlesWithoutSynopsisAreIgnored() {
        app.sql("update title set synopsis = null where id = " + KINGDOM);
        try {
            assertEquals(3, repository.countTitlesWithoutEmbedding());
        } finally {
            app.sql("update title set synopsis = 'Zombies in medieval Korea.' where id = " + KINGDOM);
        }
    }

    @Test
    void readByBatchesInIdOrder() {
        repository.saveAll(List.of(embedding(KINGDOM), embedding(INCEPTION), embedding(DUNE)));

        var batch = repository.findByTitleIdGreaterThanOrderByTitleId(INCEPTION, Limit.of(10));

        assertEquals(List.of(DUNE, KINGDOM), batch.stream().map(Embedding::getTitleId).toList());
    }
}
