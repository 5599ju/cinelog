package fr.uge.cinelog.title;

import static fr.uge.cinelog.Catalog.INCEPTION;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TitleControllerTest {

    private TestApp app;
    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeAll
    void start() {
        app = new TestApp("titlecontroller");
        Catalog.insert(app);
    }

    @AfterAll
    void stop() {
        app.close();
    }

    private HttpResponse<String> get(String url) throws IOException, InterruptedException {
        return client.send(HttpRequest.newBuilder(app.uri(url)).GET().build(), BodyHandlers.ofString());
    }

    @Test
    void byIdReturns200WithTheSheet() throws Exception {
        var response = get("/api/titles/" + INCEPTION);

        assertAll(
                () -> assertEquals(200, response.statusCode()),
                () -> assertTrue(response.body().contains("\"title\":\"Inception\"")),
                () -> assertTrue(response.body().contains("\"directors\":[\"Christopher Nolan\"]")));
    }

    @Test
    void unknownIdReturns404() throws Exception {
        assertEquals(404, get("/api/titles/999").statusCode());
    }

    @Test
    void searchReturns200() throws Exception {
        var response = get("/api/titles/search?q=inception");

        assertAll(
                () -> assertEquals(200, response.statusCode()),
                () -> assertTrue(response.body().startsWith("[")));
    }

    @Test
    void searchTooShortReturns400() throws Exception {
        assertEquals(400, get("/api/titles/search?q=a").statusCode());
    }

    @Test
    void searchWithoutQueryReturns400() throws Exception {
        assertEquals(400, get("/api/titles/search").statusCode());
    }
}
