package fr.uge.cinelog.assistant.models;

import static fr.uge.cinelog.Catalog.DUNE;
import static fr.uge.cinelog.Catalog.INCEPTION;
import static fr.uge.cinelog.Catalog.INTERSTELLAR;
import static fr.uge.cinelog.Catalog.KINGDOM;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import fr.uge.cinelog.assistant.AssistantActionService;
import fr.uge.cinelog.assistant.AssistantDto;
import fr.uge.cinelog.assistant.AssistantDto.ActionResult;
import fr.uge.cinelog.assistant.models.Discover;
import fr.uge.cinelog.embedding.EmbeddingIndex;
import fr.uge.cinelog.embedding.EmbeddingProperties;
import fr.uge.cinelog.embedding.Vectors;
import fr.uge.cinelog.title.TitleDto;
import fr.uge.cinelog.title.TitleFilter;
import fr.uge.cinelog.title.model.TitleType;
import fr.uge.cinelog.user.User;
import fr.uge.cinelog.user.UserRepository;
import fr.uge.cinelog.watchlist.WatchlistService;
import fr.uge.cinelog.watchlist.model.WatchlistStatus;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

// DISCOVER ("un film different de ce que je regarde") sur le petit catalogue de test,
// avec des vecteurs faits a la main (pas de modele d'embedding) : seules les 2 premieres composantes varient.
// Inception (1,0), Interstellar (1,0.2), Dune (1,1), Kingdom (0,1), + un talk-show (0,-1) le plus eloigne de tout.
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DiscoverTest {
    private static final long TALK_SHOW = 5;

    private TestApp app;
    private AssistantActionService actions;
    private WatchlistService watchlist;
    private long userId;

    @BeforeAll
    void start() {
        app = new TestApp("discover");
        actions = app.bean(AssistantActionService.class);
        watchlist = app.bean(WatchlistService.class);
        Catalog.insert(app);
        app.sql("""
                insert into title (id, imdb_id, title, type, release_year, duration, imdb_rating, imdb_votes,
                                   episode_count, synopsis, poster_url, country) values
                (5, 'tt3530232', 'Last Week Tonight', 'SERIE', 2014, 30, 8.9, 5000, 300,
                    'A satirical news show.', null, 'United States of America')
                """,
                "insert into genre (id, name) values (4, 'Talk-Show')",
                "insert into title_genre (title_id, genre_id) values (5, 4)");
        var index = app.bean(EmbeddingIndex.class);
        var dimensions = app.bean(EmbeddingProperties.class).dimensions();
        index.put(INCEPTION, vector(dimensions, 1, 0));
        index.put(INTERSTELLAR, vector(dimensions, 1, 0.2f));
        index.put(DUNE, vector(dimensions, 1, 1));
        index.put(KINGDOM, vector(dimensions, 0, 1));
        index.put(TALK_SHOW, vector(dimensions, 0, -1));
    }

    @AfterAll
    void stop() {
        app.close();
    }

    @BeforeEach
    void clean() {
        app.sql("delete from watchlist", "delete from app_user");
        userId = app.bean(UserRepository.class).saveAndFlush(new User("alice")).getId();
    }

    private static float[] vector(int dimensions, float x, float y) {
        var vector = new float[dimensions];
        vector[0] = x;
        vector[1] = y;
        return Vectors.truncate(vector, dimensions);
    }

    private static List<Long> ids(List<TitleDto> list) {
        return list.stream().map(TitleDto::id).sorted().toList();
    }

    @Test
    void emptyWatchlistAsksForTitles() {
        var result = actions.execute(userId, new Discover(TitleFilter.NONE));

        assertAll(
                () -> assertTrue(result.titles().isEmpty()),
                () -> assertTrue(result.message().contains("habitudes")));
    }

    @Test
    void proposesEverythingButTheWatchlist() {
        watchlist.add(userId, INCEPTION, WatchlistStatus.WATCHED);

        var result = actions.execute(userId, new Discover(TitleFilter.NONE));

        // les emissions ne sont pas exclues : le talk-show (le plus eloigne) est propose
        assertEquals(List.of(INTERSTELLAR, DUNE, KINGDOM, TALK_SHOW), ids(result.titles()));
    }

    @Test
    void keepsTheTitleType() {
        watchlist.add(userId, INCEPTION, WatchlistStatus.WATCHED);

        var result = actions.execute(userId, new Discover(new TitleFilter(TitleType.SERIE, null, null, null, null)));

        assertEquals(List.of(KINGDOM, TALK_SHOW), ids(result.titles()));   // les deux series, pas les films
    }

    @Test
    void lesserKnownKeepsOnlyTitlesWithFewVotes() {
        watchlist.add(userId, INCEPTION, WatchlistStatus.WATCHED);
        var lesserKnown = new TitleFilter(null, null, null, null, null, true);

        var result = actions.execute(userId, new Discover(lesserKnown));

        assertAll(
                () -> assertEquals(List.of(TALK_SHOW), ids(result.titles())),   // le seul titre de moins de 20 000 votes
                () -> assertTrue(result.message().contains("peu connus")));
    }
}
