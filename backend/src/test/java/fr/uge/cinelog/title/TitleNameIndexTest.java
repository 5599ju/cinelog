package fr.uge.cinelog.title;

import static fr.uge.cinelog.Catalog.*;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;


@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TitleNameIndexTest {

    private TestApp app;
    private TitleNameIndex index;

    @BeforeAll
    void start() {
        app = new TestApp("titlenameindex");
        Catalog.insert(app);
        index = new TitleNameIndex(app.bean(TitleRepository.class));
    }

    @AfterAll
    void stop() {
        app.close();
    }

    @Test
    void exactIgnoresCaseAndSpaces() {
        assertEquals(List.of(INTERSTELLAR), index.exact("  INTERSTELLAR ", 5));
    }

    @Test
    void exactNeedsTheWholeName() {
        assertTrue(index.exact("Inter", 5).isEmpty());
    }

    @Test
    void containingIsSortedByVotes() {
        assertEquals(List.of(INCEPTION, INTERSTELLAR, KINGDOM), index.containing("in", 10));
    }

    @Test
    void containingKeepsAtMostMax() {
        assertEquals(List.of(INCEPTION), index.containing("in", 1));
    }

    @Test
    void votesOfKnownAndUnknownTitles() {
        assertAll(
                () -> assertEquals(90_000, index.votes(KINGDOM)),
                () -> assertEquals(0, index.votes(999)));
    }

    @Test
    void nullRepositoryThrows() {
        assertThrows(NullPointerException.class, () -> new TitleNameIndex(null));
    }
}
