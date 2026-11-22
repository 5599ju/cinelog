package fr.uge.cinelog.assistant;

import static fr.uge.cinelog.Catalog.*;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import fr.uge.cinelog.user.User;
import fr.uge.cinelog.user.UserRepository;
import java.io.IOException;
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
class AssistantControllerTest {

    private TestApp app;
    private final HttpClient client = HttpClient.newHttpClient();
    private long userId;

    @BeforeAll
    void start() {
        app = new TestApp("assistantcontroller");
        Catalog.insert(app);
    }

    @AfterAll
    void stop() {
        app.close();
    }

    @BeforeEach
    void clean() {
        app.sql("delete from chat_message", "delete from chat_conversation", "delete from watchlist", "delete from app_user");
        userId = app.bean(UserRepository.class).saveAndFlush(new User("alice")).getId();
    }

    // POST sur /api/users/{userId}/assistant + path
    private HttpResponse<String> post(String path, String json) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(app.uri("/api/users/" + userId + "/assistant" + path))
                .header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString(json))
                .build();
        return client.send(request, BodyHandlers.ofString());
    }

    //POST /assistant

    @Test
    void askEmptyMessageReturns400() throws Exception {
        assertEquals(400, post("", "{\"message\":\"   \"}").statusCode());
    }

    @Test
    void askTooLongMessageReturns400() throws Exception {
        assertEquals(400, post("", "{\"message\":\"" + "a".repeat(501) + "\"}").statusCode());
    }

    //POSST /assistant/choice

    @Test
    void choiceReturns200() throws Exception {
        var res = post("/choice", "{\"action\":{\"type\":\"INFO\",\"title\":\"Inception\"},\"titleId\":" + INCEPTION + "}");

        assertEquals(200, res.statusCode());
        assertTrue(res.body().contains("\"messages\":[\"Voici les informations sur Inception.\"]"));
    }

    @Test
    void choiceTitleIdZeroReturns400() throws Exception {
        assertEquals(400, post("/choice", "{\"action\":{\"type\":\"INFO\",\"title\":\"Inception\"},\"titleId\":0}").statusCode());
    }

    @Test
    void choiceWithoutActionReturns400() throws Exception {
        assertEquals(400, post("/choice", "{\"titleId\":1}").statusCode());
    }

    @Test
    void choiceUnknownTypeReturns400() throws Exception {
        assertEquals(400, post("/choice", "{\"action\":{\"type\":\"DANCE\"},\"titleId\":1}").statusCode());
    }

    //POST /assistant/person-choice

    @Test
    void personChoiceReturns200() throws Exception {
        var res = post("/person-choice", "{\"personId\":" + CHRISTOPHER_NOLAN + "}");

        assertEquals(200, res.statusCode());
        assertTrue(res.body().contains("\"messages\":[\"Titres de Christopher Nolan :\"]"));
    }

    @Test
    void personChoiceIdZeroReturns400() throws Exception {
        assertEquals(400, post("/person-choice", "{\"personId\":0}").statusCode());
    }

    //POST /assistant/recommend-any

    @Test
    void recommendAnyReturns200() throws Exception {
        var res = post("/recommend-any", "{\"filter\":null}");

        assertEquals(200, res.statusCode());
        assertTrue(res.body().contains("pour que je puisse te recommander"));
    }
}
