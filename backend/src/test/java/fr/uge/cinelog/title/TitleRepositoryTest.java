package fr.uge.cinelog.title;

import static fr.uge.cinelog.Catalog.*;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import fr.uge.cinelog.title.model.Title;
import fr.uge.cinelog.title.model.TitleType;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.data.domain.Limit;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TitleRepositoryTest {

    private TestApp app;
    private TitleRepository repository;

    @BeforeAll
    void start() {
        app = new TestApp("titlerepository");
        Catalog.insert(app);
        repository = app.bean(TitleRepository.class);
    }

    @AfterAll
    void stop() {
        app.close();
    }

    private static List<Long> ids(List<Title> titles) {
        return titles.stream().map(Title::getId).toList();
    }

    private Set<Long> matching(TitleType type, String genre, String country, Integer from, Integer to, Long maxVotes) {
        return Set.copyOf(repository.findIdsMatching(type, genre, country, from, to, maxVotes));
    }

    @Test
    void findByPersonMostVotedFirstAndLimited() {
        assertAll(
                () -> assertEquals(List.of(INCEPTION, INTERSTELLAR), ids(repository.findByPerson(CHRISTOPHER_NOLAN, Limit.unlimited()))),
                () -> assertEquals(List.of(INCEPTION), ids(repository.findByPerson(CHRISTOPHER_NOLAN, Limit.of(1)))),
                () -> assertTrue(repository.findByPerson(999, Limit.unlimited()).isEmpty()));
    }

    @Test
    void findAllNamesReadsIdNameAndVotes() {
        assertTrue(repository.findAllNames().contains(new TitleName(DUNE, "Dune", 200_000L)));
    }

    @Test
    void findIdsMatchingWithoutCriterionReturnsEverything() {
        assertEquals(Set.of(INCEPTION, INTERSTELLAR, DUNE, KINGDOM), matching(null, null, null, null, null, null));
    }

    @Test
    void findIdsMatchingCombinesCriteria() {
        assertAll(
                () -> assertEquals(Set.of(INTERSTELLAR), matching(TitleType.MOVIE, "Adventure", null, null, null, null)),
                () -> assertEquals(Set.of(DUNE), matching(null, "Sci-Fi", null, null, 1999, null)),
                () -> assertEquals(Set.of(KINGDOM), matching(null, null, null, null, null, 100_000L)));
    }

    @Test
    void titlesNeverFetchedFromTmdbMostVotedFirst() {
        assertAll(
                () -> assertEquals(List.of(INCEPTION, INTERSTELLAR), ids(repository.findByTmdbFetchedAtIsNullOrderByImdbVotesDesc(Limit.of(2)))),
                () -> assertEquals(4, repository.countByTmdbFetchedAtIsNull()));
    }
}
