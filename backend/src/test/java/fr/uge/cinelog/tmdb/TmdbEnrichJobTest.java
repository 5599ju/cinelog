package fr.uge.cinelog.tmdb;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import fr.uge.cinelog.title.TitleRepository;
import fr.uge.cinelog.tmdb.FakeTmdb.Reply;
import java.io.IOException;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

// Les 4 titres du catalogue de test n'ont jamais ete interroges sur TMDb (tmdb_fetched_at NULL).
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TmdbEnrichJobTest {
    private static final String IMAGES = "https://image.tmdb.org/t/p/w500";

    private TestApp app;
    private FakeTmdb tmdb;
    private TitleRepository titles;

    @BeforeAll
    void start() throws IOException {
        app = new TestApp("tmdbenrichjob");
        Catalog.insert(app);
        tmdb = new FakeTmdb();
        titles = app.bean(TitleRepository.class);
    }

    @AfterAll
    void stop() {
        tmdb.close();
        app.close();
    }

    @BeforeEach
    void clean() {
        tmdb.reset();
        app.sql("update title set tmdb_fetched_at = null");
    }

    private TmdbEnrichJob job(String token) {
        var properties = new TmdbProperties(token, tmdb.baseUrl(), IMAGES, "en-US");
        return new TmdbEnrichJob(new TmdbService(new TmdbClient(properties), properties, titles), titles);
    }

    @Test
    void runCompletesEveryTitle() throws InterruptedException {
        job("secret").run();   // aucune reponse prevue : 404 pour tous, enregistres sans donnees

        assertAll(
                () -> assertEquals(0, titles.countByTmdbFetchedAtIsNull()),
                () -> assertEquals(4, tmdb.requests().size()));
    }

    @Test
    void withoutTokenNothingIsAsked() throws InterruptedException {
        job(null).run();

        assertAll(
                () -> assertEquals(4, titles.countByTmdbFetchedAtIsNull()),
                () -> assertTrue(tmdb.requests().isEmpty()));
    }

    @Test
    void tooManyRequestsWaitsThenRetries() throws InterruptedException {
        tmdb.reply("/find/tt1375666",
                new Reply(429, "{}", Map.of("Retry-After", "0")),
                new Reply(200, "{\"movie_results\":[],\"tv_results\":[]}", Map.of()));

        job("secret").run();

        assertAll(
                () -> assertEquals(0, titles.countByTmdbFetchedAtIsNull()),
                () -> assertEquals(5, tmdb.requests().size()));   // Inception demande 2 fois
    }

    @Test
    void serverErrorStopsTheJob() throws InterruptedException {
        tmdb.reply("/find/tt1375666", new Reply(500, "{}", Map.of()));

        job("secret").run();   // Inception est le plus vote : premier titre, la tache s'arrete

        assertEquals(4, titles.countByTmdbFetchedAtIsNull());
    }
}
