package fr.uge.cinelog.watchlist;

import static fr.uge.cinelog.Catalog.INCEPTION;
import static fr.uge.cinelog.Catalog.INTERSTELLAR;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import fr.uge.cinelog.title.TitleRepository;
import fr.uge.cinelog.user.User;
import fr.uge.cinelog.user.UserRepository;
import fr.uge.cinelog.watchlist.model.Watchlist;
import fr.uge.cinelog.watchlist.model.WatchlistStatus;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.transaction.support.TransactionTemplate;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class WatchlistRepositoryTest {

    private TestApp app;
    private WatchlistRepository repository;
    private User alice;

    @BeforeAll
    void start() {
        app = new TestApp("watchlistrepository");
        repository = app.bean(WatchlistRepository.class);
        Catalog.insert(app);
    }

    @AfterAll
    void stop() {
        app.close();
    }

    @BeforeEach
    void clean() {
        app.sql("delete from watchlist", "delete from app_user");
        alice = app.bean(UserRepository.class).saveAndFlush(new User("alice"));
    }

    private void save(User user, long titleId, WatchlistStatus status) {
        var title = app.bean(TitleRepository.class).findById(titleId).orElseThrow();
        repository.saveAndFlush(new Watchlist(user, title, status));
    }

    @Test
    void findByUserNewestFirst() {
        save(alice, INTERSTELLAR, WatchlistStatus.TO_WATCH);
        save(alice, INCEPTION, WatchlistStatus.WATCHED);

        var titles = repository.findByUser_IdOrderByAddedAtDesc(alice.getId()).stream()
                .map(w -> w.getTitle().getTitle())   // titre deja charge grace a @EntityGraph
                .toList();

        assertEquals(List.of("Inception", "Interstellar"), titles);
    }

    @Test
    void findByUserIgnoresOtherUsers() {
        var bob = app.bean(UserRepository.class).saveAndFlush(new User("bob"));
        save(bob, INCEPTION, WatchlistStatus.TO_WATCH);

        assertTrue(repository.findByUser_IdOrderByAddedAtDesc(alice.getId()).isEmpty());
    }

    @Test
    void findByUserAndTitleExisting() {
        save(alice, INCEPTION, WatchlistStatus.WATCHING);

        var found = repository.findByUser_IdAndTitle_Id(alice.getId(), INCEPTION);

        assertTrue(found.isPresent());
        assertEquals(WatchlistStatus.WATCHING, found.get().getStatus());
    }

    @Test
    void deleteByUserRemovesHisRows() {
        save(alice, INCEPTION, WatchlistStatus.TO_WATCH);
        save(alice, INTERSTELLAR, WatchlistStatus.WATCHED);

        app.bean(TransactionTemplate.class)
                .executeWithoutResult(_ -> repository.deleteByUser_Id(alice.getId()));   // un delete derive doit etre dans une transaction

        assertTrue(repository.findByUser_IdOrderByAddedAtDesc(alice.getId()).isEmpty());
    }

    @Test
    void findByUserAndTitleAbsentIsEmpty() {
        assertTrue(repository.findByUser_IdAndTitle_Id(alice.getId(), INCEPTION).isEmpty());
    }
}
