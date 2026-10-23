package fr.uge.cinelog.user;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.TestApp;
import java.io.IOException;
import java.net.CookieManager;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UserControllerTest {

    private TestApp app;
    private HttpClient client;

    @BeforeAll
    void start() {
        app = new TestApp("usercontroller");
    }

    @AfterAll
    void stop() {
        app.close();
    }

    @BeforeEach
    void clean() {
        app.bean(UserRepository.class).deleteAll();
        client = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();

    }

    private HttpResponse<String> postJson(String path, String json)
            throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(app.uri(path))
                .header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString(json))
                .build();
        return client.send(request, BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(app.uri(path)).GET().build();
        return client.send(request, BodyHandlers.ofString());
    }

    // ---------- register ----------

    @Test
    void registerReturns201() throws Exception {
        var res = postJson("/api/user/register", "{\"pseudo\":\"alice\"}");

        assertEquals(201, res.statusCode());
        assertTrue(res.body().contains("\"pseudo\":\"alice\""));
    }

    @Test
    void registerDuplicateReturns409() throws Exception {
        postJson("/api/user/register", "{\"pseudo\":\"alice\"}");

        var res = postJson("/api/user/register", "{\"pseudo\":\"alice\"}");

        assertEquals(409, res.statusCode());
        assertTrue(res.body().contains("\"detail\":\"Pseudo déjà pris : alice\""));
    }

    @Test
    void registerInvalidReturns400() throws Exception {
        var res = postJson("/api/user/register", "{\"pseudo\":\"<b>\"}");

        assertEquals(400, res.statusCode());
    }

    // ---------- login ----------

    @Test
    void loginReturns200() throws Exception {
        postJson("/api/user/register", "{\"pseudo\":\"alice\"}");

        var res = postJson("/api/user/login", "{\"pseudo\":\"alice\"}");

        assertEquals(200, res.statusCode());
        assertTrue(res.body().contains("\"pseudo\":\"alice\""));
    }

    @Test
    void loginUnknownReturns404() throws Exception {
        var res = postJson("/api/user/login", "{\"pseudo\":\"ghost\"}");

        assertEquals(404, res.statusCode());
        assertTrue(res.body().contains("\"detail\":\"Utilisateur inconnu : ghost\""));
    }

    // ---------- logout ----------

    @Test
    void logoutReturns204() throws Exception {
        postJson("/api/user/register", "{\"pseudo\":\"alice\"}");

        var res = postJson("/api/user/logout", "");

        assertEquals(204, res.statusCode());
    }

    // ---------- list ----------

    @Test
    void listReturnsAllUsers() throws Exception {
        postJson("/api/user/register", "{\"pseudo\":\"alice\"}");
        postJson("/api/user/register", "{\"pseudo\":\"bob\"}");

        var res = get("/api/user/list");

        assertEquals(200, res.statusCode());
        assertTrue(res.body().contains("\"pseudo\":\"alice\""));
        assertTrue(res.body().contains("\"pseudo\":\"bob\""));
    }
}
