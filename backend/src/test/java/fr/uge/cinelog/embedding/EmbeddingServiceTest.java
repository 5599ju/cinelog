package fr.uge.cinelog.embedding;

import static fr.uge.cinelog.Catalog.*;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import fr.uge.cinelog.embedding.EmbeddingService.SemanticMatch;
import fr.uge.cinelog.title.TitleRepository;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// Sans le modele d'embedding : le moteur est une lambda qui renvoie toujours (1, 0, 0...),
// et l'index contient des vecteurs faits a la main (seules les 2 premieres composantes varient) :
// Inception (1,0), Interstellar (1,0.2), Dune (1,1), Kingdom (0,1).
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EmbeddingServiceTest {
    private static final int DIMENSIONS = 128;

    private TestApp app;
    private EmbeddingService service;

    @BeforeAll
    void start() {
        app = new TestApp("embeddingservice");
        Catalog.insert(app);
        var index = new EmbeddingIndex(new EmbeddingProperties(Path.of("model.gguf"), 1, DIMENSIONS));
        index.put(INCEPTION, unit(1, 0));
        index.put(INTERSTELLAR, unit(1, 0.2f));
        index.put(DUNE, unit(1, 1));
        index.put(KINGDOM, unit(0, 1));
        EmbeddingEngine engine = _ -> vector(2, 0);   // pas encore de norme 1 : vector() la remet
        service = new EmbeddingService(engine, new EmbeddingProperties(Path.of("model.gguf"), 1, DIMENSIONS), index,
                app.bean(TitleRepository.class));
    }

    @AfterAll
    void stop() {
        app.close();
    }

    private static float[] vector(float x, float y) {
        var vector = new float[DIMENSIONS];
        vector[0] = x;
        vector[1] = y;
        return vector;
    }

    // les vecteurs de l'index sont de norme 1 (comme ceux calcules par EmbeddingService.vector)
    private static float[] unit(float x, float y) {
        return Vectors.truncate(vector(x, y), DIMENSIONS);
    }

    private static List<Long> ids(List<SemanticMatch> matches) {
        return matches.stream().map(match -> match.title().id()).toList();
    }

    @Test
    void documentsContainTitleGenresAndSynopsis() {
        var documents = app.bean(EmbeddingService.class).documents(List.of(INTERSTELLAR));

        assertEquals(List.of(new EmbeddingService.Document(INTERSTELLAR,
                "title: Interstellar | text: Adventure, Sci-Fi. Explorers travel through a wormhole.")), documents);
    }

    @Test
    void vectorHasTheStoredSizeAndNorm1() {
        var vector = service.vector("anything");

        assertAll(
                () -> assertEquals(DIMENSIONS, vector.length),
                () -> assertEquals(1.0, Vectors.dot(vector, vector), 1e-6));
    }

    @Test
    void searchSortsByScore() {
        assertEquals(List.of(INCEPTION, INTERSTELLAR), ids(service.search("a thief in dreams", 2)));
    }

    @Test
    void searchKeepsOnlyAcceptedTitles() {
        assertEquals(List.of(INTERSTELLAR), ids(service.search("a thief in dreams", 1, id -> id != INCEPTION)));
    }

    @Test
    void searchInvalidQueryThrows400() {
        assertAll(
                () -> assertEquals(HttpStatus.BAD_REQUEST,
                        assertThrows(ResponseStatusException.class, () -> service.search("ab", 5)).getStatusCode()),
                () -> assertEquals(HttpStatus.BAD_REQUEST,
                        assertThrows(ResponseStatusException.class, () -> service.search("x".repeat(501), 5)).getStatusCode()),
                () -> assertEquals(HttpStatus.BAD_REQUEST,
                        assertThrows(ResponseStatusException.class, () -> service.search("dreams", 0)).getStatusCode()));
    }

    @Test
    void similarExcludesTheTitleItself() {
        assertEquals(List.of(INTERSTELLAR, DUNE), ids(service.similar(INCEPTION, 2, _ -> true)));
    }

    @Test
    void similarWithoutVectorIsEmpty() {
        assertTrue(service.similar(999, 5, _ -> true).isEmpty());
    }

    @Test
    void farthestFromGivesTheMostDifferentFirst() {
        var farthest = service.farthestFrom(List.of(INCEPTION), 2, id -> id != INCEPTION, _ -> 0);

        assertEquals(List.of(KINGDOM, DUNE), ids(farthest));
    }

    @Test
    void farthestFromAddsTheBonus() {
        var farthest = service.farthestFrom(List.of(INCEPTION), 1, id -> id != INCEPTION, id -> id == DUNE ? 1 : 0);

        assertEquals(List.of(DUNE), ids(farthest));
    }

    @Test
    void farthestFromWithoutVectorIsEmpty() {
        assertTrue(service.farthestFrom(List.of(999L), 5, _ -> true, _ -> 0).isEmpty());
    }

    @Test
    void farthestFromInvalidArgumentsThrow() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> service.farthestFrom(List.of(INCEPTION), 0, _ -> true, _ -> 0)),
                () -> assertThrows(NullPointerException.class, () -> service.farthestFrom(null, 1, _ -> true, _ -> 0)),
                () -> assertThrows(NullPointerException.class, () -> service.farthestFrom(List.of(INCEPTION), 1, null, _ -> 0)));
    }
}
