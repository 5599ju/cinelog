package fr.uge.cinelog.watchlist;

import static fr.uge.cinelog.Catalog.INCEPTION;
import static fr.uge.cinelog.Catalog.INTERSTELLAR;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import fr.uge.cinelog.user.User;
import fr.uge.cinelog.user.UserRepository;
import fr.uge.cinelog.watchlist.model.WatchlistStatus;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.function.Executable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// Tests sur une bdd en memoire (TestApp) avec le petit catalogue de test (Catalog).
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class WatchlistServiceTest {

    private TestApp app;
    private WatchlistService service;
    private long userId;

    @BeforeAll
    void start() {
        app = new TestApp("watchlistservice");
        service = app.bean(WatchlistService.class);
        Catalog.insert(app);
    }

    @AfterAll
    void stop() {
        app.close();
    }

    // avant chaque test
    @BeforeEach
    void clean() {
        app.sql("delete from watchlist", "delete from app_user");
        userId = app.bean(UserRepository.class).saveAndFlush(new User("alice")).getId();
    }

    // Verifie que l'appel est rejete avec ce code HTTP.
    private static void assertStatus(HttpStatus expected, Executable call) {
        var e = assertThrows(ResponseStatusException.class, call);
        assertEquals(expected, e.getStatusCode());
    }

    @Test
    void addThenListNewestFirst() {
        service.add(userId, INTERSTELLAR, WatchlistStatus.TO_WATCH);
        service.add(userId, INCEPTION, WatchlistStatus.WATCHING);

        var titles = service.list(userId).stream().map(WatchlistDto::title).toList();

        assertEquals(List.of("Inception", "Interstellar"), titles);
    }

    @Test
    void addTwiceThrows409() {
        service.add(userId, INCEPTION, WatchlistStatus.TO_WATCH);

        assertStatus(HttpStatus.CONFLICT, () -> service.add(userId, INCEPTION, WatchlistStatus.WATCHED));
    }

    @Test
    void addUnknownUserOrTitleThrows404() {
        assertAll(
                () -> assertStatus(HttpStatus.NOT_FOUND, () -> service.add(-1, INCEPTION, WatchlistStatus.TO_WATCH)),
                () -> assertStatus(HttpStatus.NOT_FOUND, () -> service.add(userId, -1, WatchlistStatus.TO_WATCH)));
    }

    @Test
    void addWithoutStatusThrows400() {
        assertStatus(HttpStatus.BAD_REQUEST, () -> service.add(userId, INCEPTION, null));
    }

    @Test
    void listOfUnknownUserThrows404() {
        assertStatus(HttpStatus.NOT_FOUND, () -> service.list(-1));
    }

    @Test
    void changeStatusRateAndWatchedDate() {
        service.add(userId, INCEPTION, WatchlistStatus.TO_WATCH);
        service.changeStatus(userId, INCEPTION, WatchlistStatus.WATCHED);
        service.rate(userId, INCEPTION, 5);
        var lastWeek = LocalDate.now().minusDays(7);

        var dto = service.changeWatchedDate(userId, INCEPTION, lastWeek);

        assertAll(
                () -> assertEquals(WatchlistStatus.WATCHED, dto.status()),
                () -> assertEquals(5, dto.rating()),
                () -> assertEquals(lastWeek.atStartOfDay(), dto.watchedAt()));
    }

    @Test
    void rateOutOfRangeThrows400() {
        service.add(userId, INCEPTION, WatchlistStatus.WATCHED);

        assertStatus(HttpStatus.BAD_REQUEST, () -> service.rate(userId, INCEPTION, 6));
    }

    @Test
    void rateOrDateOfUnwatchedTitleThrows409() {
        service.add(userId, INCEPTION, WatchlistStatus.TO_WATCH);

        assertAll(
                () -> assertStatus(HttpStatus.CONFLICT, () -> service.rate(userId, INCEPTION, 4)),
                () -> assertStatus(HttpStatus.CONFLICT,
                        () -> service.changeWatchedDate(userId, INCEPTION, LocalDate.now().minusDays(1))));
    }

    @Test
    void futureWatchedDateThrows400() {
        service.add(userId, INCEPTION, WatchlistStatus.WATCHED);

        assertStatus(HttpStatus.BAD_REQUEST,
                () -> service.changeWatchedDate(userId, INCEPTION, LocalDate.now().plusDays(1)));
    }

    @Test
    void removeDeletesTheRow() {
        service.add(userId, INCEPTION, WatchlistStatus.TO_WATCH);

        service.remove(userId, INCEPTION);

        assertTrue(service.list(userId).isEmpty());
    }

    // ---------- clear ----------

    @Test
    void clearRemovesOnlyHisWatchlist() {
        var bob = app.bean(UserRepository.class).saveAndFlush(new User("bob")).getId();
        service.add(userId, INCEPTION, WatchlistStatus.TO_WATCH);
        service.add(userId, INTERSTELLAR, WatchlistStatus.WATCHED);
        service.add(bob, INCEPTION, WatchlistStatus.TO_WATCH);

        service.clear(userId);

        assertAll(
                () -> assertTrue(service.list(userId).isEmpty()),
                () -> assertEquals(1, service.list(bob).size()));
    }

    @Test
    void clearUnknownUserThrows404() {
        assertStatus(HttpStatus.NOT_FOUND, () -> service.clear(-1));
    }

    @Test
    void removeAbsentTitleThrows404() {
        assertStatus(HttpStatus.NOT_FOUND, () -> service.remove(userId, INCEPTION));
    }

    @Test
    void restoreAbsentSnapshotUndoesAnAdd() {
        var before = service.snapshot(userId, INCEPTION);
        service.add(userId, INCEPTION, WatchlistStatus.WATCHED);

        service.restore(userId, before);

        assertAll(
                () -> assertTrue(before.isAbsent()),
                () -> assertTrue(service.list(userId).isEmpty()));
    }

    @Test
    void restoreUndoesAStatusChangeAndKeepsTheRating() {
        service.add(userId, INCEPTION, WatchlistStatus.WATCHED);
        service.rate(userId, INCEPTION, 5);
        var before = service.snapshot(userId, INCEPTION);
        service.changeStatus(userId, INCEPTION, WatchlistStatus.TO_WATCH);

        service.restore(userId, before);

        var entry = service.list(userId).getFirst();
        assertAll(
                () -> assertEquals(WatchlistStatus.WATCHED, entry.status()),
                () -> assertEquals(5, entry.rating()),
                () -> assertEquals(before.watchedAt(), entry.watchedAt()));
    }

    @Test
    void restoreUndoesARemove() {
        service.add(userId, INCEPTION, WatchlistStatus.WATCHED);
        service.rate(userId, INCEPTION, 4);
        var before = service.snapshot(userId, INCEPTION);
        service.remove(userId, INCEPTION);

        service.restore(userId, before);

        var entry = service.list(userId).getFirst();
        assertAll(
                () -> assertEquals(WatchlistStatus.WATCHED, entry.status()),
                () -> assertEquals(4, entry.rating()),
                () -> assertEquals(before.addedAt(), entry.addedAt()));
    }
}
