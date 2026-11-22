package fr.uge.cinelog.user;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.TestApp;
import java.util.ArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UserServiceTest {

    private TestApp app;
    private UserService service;

    @BeforeAll
    void start() {
        app = new TestApp("userservice");
        service = app.bean(UserService.class);
    }

    @AfterAll
    void stop() {
        app.close();
    }

    @BeforeEach
    void clean() {
        app.bean(UserRepository.class).deleteAll();
    }

    // ---------- register ----------

    @Test
    void registerReturnsCreatedUser() {
        var user = service.register("alice");

        assertAll(
                () -> assertTrue(user.id() > 0),
                () -> assertEquals("alice", user.pseudo()),
                () -> assertNotNull(user.createdAt()));
    }

    @Test
    void registerDuplicateThrows409() {
        service.register("alice");

        var e = assertThrows(ResponseStatusException.class, () -> service.register("alice"));

        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        assertEquals("Pseudo déjà pris : alice", e.getReason());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "ab", "abcdefghijklmnopqrstu", "a b", "<script>", "élève"})
    void registerInvalidPseudoThrows400(String pseudo) {
        var e = assertThrows(ResponseStatusException.class, () -> service.register(pseudo));

        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "abcdefghijklmnopqrst", "a_b-9"})
    void registerBoundaryPseudoAccepted(String pseudo) {
        assertEquals(pseudo, service.register(pseudo).pseudo());
    }

    // ---------- login ----------

    @Test
    void loginExistingReturnsUser() {
        var created = service.register("alice");
        var user = service.login("alice");

        assertEquals(created.id(), user.id());
        assertEquals("alice", user.pseudo());
    }

    @Test
    void loginUnknownThrows404() {
        var e = assertThrows(ResponseStatusException.class, () -> service.login("ghost"));

        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
        assertEquals("Utilisateur inconnu : ghost", e.getReason());
    }

    @Test
    void loginInvalidPseudoThrows400() {
        var e = assertThrows(ResponseStatusException.class, () -> service.login("<b>"));

        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
    }

    // ---------- findAll ----------

    @Test
    void findAllEmpty() {
        assertTrue(service.findAll().isEmpty());
    }

    @Test
    void findAllReturnsEveryUser() {
        service.register("alice");
        service.register("bob");

        var users = service.findAll();

        assertEquals(2, users.size());
    }

    // ---------- concurrence ----------

    // 10 inscriptions du meme pseudo en meme temps la base n'en accepte qu'une,
    // les 9 autres doivent recevoir un 409 (pas une erreur 500).
    @Test
    void registerSamePseudoInParallelOnlyOneSucceeds() throws InterruptedException {
        var results = new ArrayList<Future<?>>();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (var i = 0; i < 10; i++) {
                results.add(executor.submit(() -> service.register("alice")));
            }
        } // 

        var created = 0;
        for (var result : results) {
            try {
                result.get();
                created++;
            } catch (ExecutionException e) {
                var conflict = assertInstanceOf(ResponseStatusException.class, e.getCause());
                assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
            }
        }
        assertEquals(1, created);
        assertEquals(1, service.findAll().size());
    }
}
