package fr.uge.cinelog.person;

import static fr.uge.cinelog.Catalog.CHRISTOPHER_NOLAN;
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
class PersonControllerTest {

    private TestApp app;
    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeAll
    void start() {
        app = new TestApp("personcontroller");
        Catalog.insert(app);
    }

    @AfterAll
    void stop() {
        app.close();
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(app.uri(path)).GET().build();
        return client.send(request, BodyHandlers.ofString());
    }

    // ---------- GET /api/persons/{id} ----------

    @Test
    void byIdReturns200() throws Exception {
        var res = get("/api/persons/" + CHRISTOPHER_NOLAN);

        assertEquals(200, res.statusCode());
        assertTrue(res.body().contains("\"name\":\"Christopher Nolan\""));
    }

    @Test
    void byIdUnknownReturns404() throws Exception {
        assertEquals(404, get("/api/persons/999").statusCode());
    }

    @Test
    void byIdNotANumberReturns400() throws Exception {
        assertEquals(400, get("/api/persons/abc").statusCode());
    }

    // ---------- GET /api/persons?name= ----------

    @Test
    void byNameReturns200() throws Exception {
        var res = get("/api/persons?name=christopher%20nolan");   // %20 = espace dans une URL

        assertEquals(200, res.statusCode());
        assertTrue(res.body().contains("\"imdbId\":\"nm0634240\""));
    }

    @Test
    void byNameBlankReturns400() throws Exception {
        assertEquals(400, get("/api/persons?name=%20").statusCode());
    }

    @Test
    void byNameMissingReturns400() throws Exception {
        assertEquals(400, get("/api/persons").statusCode());
    }

    // ---------- GET /api/persons/{id}/titles ----------

    @Test
    void titlesReturnsHisTitles() throws Exception {
        var res = get("/api/persons/" + CHRISTOPHER_NOLAN + "/titles");

        assertEquals(200, res.statusCode());
        assertTrue(res.body().contains("\"title\":\"Inception\""));
        assertTrue(res.body().contains("\"title\":\"Interstellar\""));
    }

    @Test
    void titlesOfUnknownIsEmpty() throws Exception {
        assertEquals("[]", get("/api/persons/999/titles").body());
    }
}
