package fr.uge.cinelog.title;

import static fr.uge.cinelog.Catalog.*;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import fr.uge.cinelog.title.model.TitleType;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;


@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TitleServiceTest {

    private TestApp app;
    private TitleService service;
    private TitleService byName;

    @BeforeAll
    void start() {
        app = new TestApp("titleservice");
        Catalog.insert(app);
        service = app.bean(TitleService.class);
        var repository = app.bean(TitleRepository.class);
        byName = new TitleService(repository, new TitleNameIndex(repository));
    }

    @AfterAll
    void stop() {
        app.close();
    }

    private static List<String> names(List<TitleSummaryDto> titles) {
        return titles.stream().map(TitleSummaryDto::title).toList();
    }

    @Test
    void findByIdReturnsTheFullSheet() {
        var inception = service.findById(INCEPTION).orElseThrow();

        assertAll(
                () -> assertEquals("Inception", inception.title()),
                () -> assertEquals(List.of("Sci-Fi"), inception.genres()),
                () -> assertEquals(List.of("Christopher Nolan"), inception.directors()),
                () -> assertEquals(List.of("Leonardo DiCaprio"), inception.actors()));
    }

    @Test
    void unknownIdIsEmpty() {
        assertAll(
                () -> assertTrue(service.findById(999).isEmpty()),
                () -> assertTrue(service.findSummaryById(999).isEmpty()));
    }

    @Test
    void findSummaryById() {
        var dune = service.findSummaryById(DUNE).orElseThrow();

        assertAll(
                () -> assertEquals("Dune", dune.title()),
                () -> assertEquals(TitleType.MOVIE, dune.type()),
                () -> assertEquals(1984, dune.releaseYear()));
    }

    @Test
    void idsMatchingEachCriterion() {
        assertAll(
                () -> assertEquals(Set.of(INCEPTION, INTERSTELLAR, DUNE),
                        service.idsMatching(new TitleFilter(null, "Sci-Fi", null, null, null))),
                () -> assertEquals(Set.of(KINGDOM), service.idsMatching(new TitleFilter(TitleType.SERIE, null, null, null, null))),
                () -> assertEquals(Set.of(KINGDOM), service.idsMatching(new TitleFilter(null, null, "korea", null, null))),
                () -> assertEquals(Set.of(INCEPTION, INTERSTELLAR),
                        service.idsMatching(new TitleFilter(null, null, null, 2010, 2014))));
    }

    @Test
    void idsMatchingLesserKnownKeepsTitlesUnderTheLimit() {
        // tous les titres du catalogue de test ont plus de 20 000 votes
        assertTrue(service.idsMatching(new TitleFilter(null, null, null, null, null, true)).isEmpty());
    }

    @Test
    void votesAreReadInMemory() {
        assertAll(
                () -> assertEquals(2_600_000, byName.votes(INCEPTION)),
                () -> assertEquals(0, byName.votes(999)));
    }

    @Test
    void exactTitlesIgnoreCaseAndSpaces() {
        assertEquals(List.of("Dune"), names(byName.exactTitles("  dUNE ", 5)));
    }

    @Test
    void existsNeedsTheExactName() {
        assertAll(
                () -> assertTrue(byName.exists("inception")),
                () -> assertFalse(byName.exists("Incep")));
    }

    @Test
    void candidatesExactAndMostKnownIsTheOnlyOne() {
        var candidates = byName.candidates("Inception", 5);

        assertAll(
                () -> assertTrue(candidates.exact()),
                () -> assertEquals(List.of("Inception"), names(candidates.titles())));
    }

    @Test
    void candidatesWithoutExactNameAreApproximate() {
        var candidates = byName.candidates("in", 5);

        assertAll(
                () -> assertFalse(candidates.exact()),
                () -> assertEquals(List.of("Inception", "Interstellar", "Kingdom"), names(candidates.titles())));
    }

    @Test
    void candidatesUnknownNameIsEmpty() {
        assertTrue(byName.candidates("Zorglub", 5).titles().isEmpty());
    }

    @Test
    void candidatesCopiesTheList() {
        var titles = new ArrayList<TitleSummaryDto>();
        var candidates = new TitleService.Candidates(false, titles);

        assertThrows(UnsupportedOperationException.class, () -> candidates.titles().clear());
    }

    @Test
    void searchReturnsTheMostVotedFirst() {
        assertEquals(List.of("Inception", "Interstellar", "Kingdom"), names(byName.search("IN")));
    }

    @Test
    void searchTooShortThrows400() {
        var e = assertThrows(ResponseStatusException.class, () -> byName.search(" a "));

        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
    }

    @Test
    void titlesOfAPersonMostVotedFirst() {
        assertAll(
                () -> assertEquals(List.of("Inception", "Interstellar"), names(service.titlesOf(CHRISTOPHER_NOLAN))),
                () -> assertEquals(List.of("Inception"), names(service.mostKnownTitles(CHRISTOPHER_NOLAN, 1))));
    }

    @Test
    void mostKnownTitleOfAPerson() {
        assertAll(
                () -> assertEquals("Interstellar", service.mostKnownTitle(JONATHAN_NOLAN).orElseThrow().title()),
                () -> assertTrue(service.mostKnownTitle(999).isEmpty()));
    }

    @Test
    void nullArgumentsThrow() {
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> service.idsMatching(null)),
                () -> assertThrows(NullPointerException.class, () -> byName.search(null)),
                () -> assertThrows(NullPointerException.class, () -> byName.exists(null)));
    }
}
