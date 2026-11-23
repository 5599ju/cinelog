package fr.uge.cinelog.tmdb;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.tmdb.TmdbResponses.Result;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.web.client.HttpClientErrorException;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TmdbClientTest {
    private static final String IMAGES = "https://image.tmdb.org/t/p/w500";

    private FakeTmdb tmdb;
    private TmdbClient client;

    @BeforeAll
    void start() throws IOException {
        tmdb = new FakeTmdb();
        client = new TmdbClient(new TmdbProperties("secret", tmdb.baseUrl(), IMAGES, "en-US"));
    }

    @AfterAll
    void stop() {
        tmdb.close();
    }

    @BeforeEach
    void clean() {
        tmdb.reset();
    }

    @Test
    void findByImdbIdSendsTheTokenAndTheImdbId() {
        tmdb.reply("/find/tt1375666", "{\"movie_results\":[{\"id\":27205}]}");

        var found = client.findByImdbId("tt1375666");

        assertAll(
                () -> assertEquals(List.of(new Result(27205)), found.movieResults()),
                () -> assertEquals(List.of("/find/tt1375666?external_source=imdb_id"), tmdb.requests()),
                () -> assertEquals(List.of("Bearer secret"), tmdb.authorizations()));
    }

    @Test
    void movieAndTvDetailsAskTheLanguage() {
        tmdb.reply("/movie/27205", "{\"id\":27205,\"overview\":\"A thief.\"}");
        tmdb.reply("/tv/70523", "{\"id\":70523,\"overview\":\"Zombies.\"}");

        assertAll(
                () -> assertEquals("A thief.", client.movieDetails(27205, "en-US").overview()),
                () -> assertEquals("Zombies.", client.tvDetails(70523, "en-US").overview()),
                () -> assertEquals(List.of("/movie/27205?language=en-US", "/tv/70523?language=en-US"), tmdb.requests()));
    }

    @Test
    void unknownTitleThrowsNotFound() {
        assertThrows(HttpClientErrorException.NotFound.class, () -> client.findByImdbId("tt0000000"));
    }

    @Test
    void imageUrlAddsTheBaseUrl() {
        assertAll(
                () -> assertEquals(Optional.of(IMAGES + "/abc.jpg"), client.imageUrl("/abc.jpg")),
                () -> assertTrue(client.imageUrl(null).isEmpty()),
                () -> assertTrue(client.imageUrl(" ").isEmpty()));
    }

    @Test
    void nullPropertiesThrow() {
        assertThrows(NullPointerException.class, () -> new TmdbClient(null));
    }
}
