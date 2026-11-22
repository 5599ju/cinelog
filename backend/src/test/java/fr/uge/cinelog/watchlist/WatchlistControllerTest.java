package fr.uge.cinelog.watchlist;

import static fr.uge.cinelog.Catalog.INCEPTION;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import fr.uge.cinelog.user.User;
import fr.uge.cinelog.user.UserRepository;
import fr.uge.cinelog.watchlist.WatchlistController.AddRequest;
import fr.uge.cinelog.watchlist.WatchlistController.RatingRequest;
import fr.uge.cinelog.watchlist.WatchlistController.StatusRequest;
import fr.uge.cinelog.watchlist.WatchlistController.WatchedDateRequest;
import fr.uge.cinelog.watchlist.model.WatchlistStatus;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class WatchlistControllerTest {

    private TestApp app;
    private final HttpClient client = HttpClient.newHttpClient();
    private String path;   // ex : "/api/users/7/watchlist"

    @BeforeAll
    void start() {
        app = new TestApp("watchlistcontroller");
        Catalog.insert(app);
    }

    @AfterAll
    void stop() {
        app.close();
    }

    @BeforeEach
    void clean() {
        app.sql("delete from watchlist", "delete from app_user");
        var userId = app.bean(UserRepository.class).saveAndFlush(new User("alice")).getId();
        path = "/api/users/" + userId + "/watchlist";
    }

    // envoie une requete (GET, POST, PATCH, PUT, DELETE) avec un corps JSON (vide si json == "")
    private HttpResponse<String> send(String method, String url, String json)
            throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(app.uri(url))
                .header("Content-Type", "application/json")
                .method(method, json.isEmpty() ? BodyPublishers.noBody() : BodyPublishers.ofString(json))
                .build();
        return client.send(request, BodyHandlers.ofString());
    }

    // ajoute Inception a la watchlist d'alice avec ce statut
    private HttpResponse<String> addInception(String status) throws IOException, InterruptedException {
        return send("POST", path, "{\"titleId\":" + INCEPTION + ",\"status\":\"" + status + "\"}");
    }


    @Test
    void listEmptyReturns200() throws Exception {
        var res = send("GET", path, "");

        assertEquals(200, res.statusCode());
        assertEquals("[]", res.body());
    }

    @Test
    void addReturns201ThenListContainsIt() throws Exception {
        var res = addInception("TO_WATCH");

        assertEquals(201, res.statusCode());
        assertTrue(res.body().contains("\"title\":\"Inception\""));
        assertTrue(send("GET", path, "").body().contains("\"title\":\"Inception\""));
    }

    @Test
    void addTwiceReturns409() throws Exception {
        addInception("TO_WATCH");

        assertEquals(409, addInception("WATCHED").statusCode());
    }

    @Test
    void addWithoutStatusReturns400() throws Exception {
        var res = send("POST", path, "{\"titleId\":" + INCEPTION + "}");

        assertEquals(400, res.statusCode());
    }

    @Test
    void addUnknownStatusReturns400() throws Exception {
        assertEquals(400, addInception("SEEN").statusCode());
    }

    @Test
    void unknownUserReturns404() throws Exception {
        assertEquals(404, send("GET", "/api/users/999999/watchlist", "").statusCode());
    }


    @Test
    void changeStatusReturns200() throws Exception {
        addInception("TO_WATCH");

        var res = send("PATCH", path + "/" + INCEPTION + "/status", "{\"status\":\"WATCHED\"}");

        assertEquals(200, res.statusCode());
        assertTrue(res.body().contains("\"status\":\"WATCHED\""));
    }

    @Test
    void rateWatchedReturns200() throws Exception {
        addInception("WATCHED");

        var res = send("PUT", path + "/" + INCEPTION + "/rating", "{\"rating\":4}");

        assertEquals(200, res.statusCode());
        assertTrue(res.body().contains("\"rating\":4"));
    }

    @Test
    void rateNotWatchedReturns409() throws Exception {
        addInception("TO_WATCH");

        assertEquals(409, send("PUT", path + "/" + INCEPTION + "/rating", "{\"rating\":4}").statusCode());
    }

    @Test
    void changeWatchedDateReturns200() throws Exception {
        addInception("WATCHED");

        var res = send("PUT", path + "/" + INCEPTION + "/watched-at", "{\"watchedAt\":\"2025-01-15\"}");

        assertEquals(200, res.statusCode());
        assertTrue(res.body().contains("2025-01-15"));
    }


    @Test
    void removeReturns204ThenAbsentReturns404() throws Exception {
        addInception("TO_WATCH");

        assertEquals(204, send("DELETE", path + "/" + INCEPTION, "").statusCode());
        assertEquals(404, send("DELETE", path + "/" + INCEPTION, "").statusCode());
    }


    @Test
    void requestsRejectMissingFields() {
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new AddRequest(null, WatchlistStatus.TO_WATCH)),
                () -> assertThrows(NullPointerException.class, () -> new AddRequest(1L, null)),
                () -> assertThrows(NullPointerException.class, () -> new StatusRequest(null)),
                () -> assertThrows(NullPointerException.class, () -> new RatingRequest(null)),
                () -> assertThrows(NullPointerException.class, () -> new WatchedDateRequest(null)));
    }

    @Test
    void requestsKeepTheirValues() {
        var date = LocalDate.of(2025, 1, 15);
        assertAll(
                () -> assertEquals(1L, new AddRequest(1L, WatchlistStatus.WATCHED).titleId()),
                () -> assertEquals(WatchlistStatus.WATCHING, new StatusRequest(WatchlistStatus.WATCHING).status()),
                () -> assertEquals(3, new RatingRequest(3).rating()),
                () -> assertEquals(date, new WatchedDateRequest(date).watchedAt()));
    }
}
