package fr.uge.cinelog.embedding;

import static org.junit.jupiter.api.Assertions.*;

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
class EmbeddingControllerTest {

    private TestApp app;
    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeAll
    void start() {
        app = new TestApp("embeddingcontroller");
    }

    @AfterAll
    void stop() {
        app.close();
    }

    private HttpResponse<String> get(String url) throws IOException, InterruptedException {
        return client.send(HttpRequest.newBuilder(app.uri(url)).GET().build(), BodyHandlers.ofString());
    }

    @Test
    void searchReturns200() throws Exception {
        var response = get("/api/embeddings/search?q=a+hacker+discovers+reality+is+a+simulation&max=3");

        assertAll(
                () -> assertEquals(200, response.statusCode()),
                () -> assertTrue(response.body().startsWith("[")));
    }

    @Test
    void searchTooShortReturns400() throws Exception {
        assertEquals(400, get("/api/embeddings/search?q=ab").statusCode());
    }

    @Test
    void searchInvalidMaxReturns400() throws Exception {
        assertEquals(400, get("/api/embeddings/search?q=dreams&max=0").statusCode());
    }
}
