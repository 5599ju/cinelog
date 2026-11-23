package fr.uge.cinelog.tmdb;

import static fr.uge.cinelog.Catalog.*;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import fr.uge.cinelog.title.TitleRepository;
import fr.uge.cinelog.title.model.Title;
import java.io.IOException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

// Base de test (catalogue) + faux serveur TMDb
// Inception : film tt1375666, Kingdom : serie tt6611916
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TmdbServiceTest {
    private static final String IMAGES = "https://image.tmdb.org/t/p/w500";

    private TestApp app;
    private FakeTmdb tmdb;
    private TitleRepository titles;
    private TmdbService service;

    @BeforeAll
    void start() throws IOException {
        app = new TestApp("tmdbservice");
        Catalog.insert(app);
        tmdb = new FakeTmdb();
        titles = app.bean(TitleRepository.class);
        var properties = new TmdbProperties("secret", tmdb.baseUrl(), IMAGES, "en-US");
        service = new TmdbService(new TmdbClient(properties), properties, titles);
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

    private Title title(long id) {
        return titles.findById(id).orElseThrow();
    }

    @Test
    void movieGetsSynopsisPosterAndCountries() {
        tmdb.reply("/find/tt1375666", "{\"movie_results\":[{\"id\":27205}],\"tv_results\":[]}");
        tmdb.reply("/movie/27205", """
                {"id":27205,"overview":"A thief who steals secrets.","poster_path":"/inception.jpg",
                 "production_countries":[{"name":"United Kingdom"},{"name":"United States of America"}]}""");

        service.enrich(INCEPTION);

        var inception = title(INCEPTION);
        assertAll(
                () -> assertTrue(inception.isTmdbFetched()),
                () -> assertEquals("A thief who steals secrets.", inception.getSynopsis()),
                () -> assertEquals(IMAGES + "/inception.jpg", inception.getPosterUrl()),
                () -> assertEquals("United Kingdom, United States of America", inception.getCountry()));
    }

    @Test
    void serieUsesTheTvDetails() {
        tmdb.reply("/find/tt6611916", "{\"movie_results\":[],\"tv_results\":[{\"id\":70523}]}");
        tmdb.reply("/tv/70523", "{\"id\":70523,\"overview\":\"Zombies in Joseon.\",\"production_countries\":[]}");

        service.enrich(KINGDOM);

        var kingdom = title(KINGDOM);
        assertAll(
                () -> assertEquals("Zombies in Joseon.", kingdom.getSynopsis()),
                () -> assertNull(kingdom.getPosterUrl()),
                () -> assertNull(kingdom.getCountry()),
                () -> assertTrue(tmdb.requests().contains("/tv/70523?language=en-US")));
    }

    @Test
    void titleUnknownToTmdbIsMarkedFetched() {
        service.enrich(DUNE);   // pas de reponse prevue : le faux serveur renvoie 404

        assertAll(
                () -> assertTrue(title(DUNE).isTmdbFetched()),
                () -> assertNull(title(DUNE).getSynopsis()));
    }

    @Test
    void noResultOfTheRightTypeIsMarkedFetched() {
        tmdb.reply("/find/tt0816692", "{\"movie_results\":[],\"tv_results\":[{\"id\":1}]}");

        service.enrich(INTERSTELLAR);

        assertAll(
                () -> assertTrue(title(INTERSTELLAR).isTmdbFetched()),
                () -> assertEquals(1, tmdb.requests().size()));   // pas de /tv : Interstellar est un film
    }

    @Test
    void titleAlreadyFetchedIsNotAskedAgain() {
        app.sql("update title set tmdb_fetched_at = current_timestamp where id = " + INCEPTION);

        service.enrich(INCEPTION);

        assertTrue(tmdb.requests().isEmpty());
    }

    @Test
    void enabledOnlyWithAToken() {
        var withoutToken = new TmdbProperties(null, tmdb.baseUrl(), IMAGES, "en-US");

        assertAll(
                () -> assertTrue(service.isEnabled()),
                () -> assertFalse(new TmdbService(new TmdbClient(withoutToken), withoutToken, titles).isEnabled()));
    }
}
