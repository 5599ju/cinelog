package fr.uge.cinelog.assistant;

import static fr.uge.cinelog.Catalog.*;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import fr.uge.cinelog.assistant.AssistantDto.ActionResult;
import fr.uge.cinelog.assistant.models.Add;
import fr.uge.cinelog.assistant.models.ChangeStatus;
import fr.uge.cinelog.assistant.models.Clear;
import fr.uge.cinelog.assistant.models.Help;
import fr.uge.cinelog.assistant.models.Info;
import fr.uge.cinelog.assistant.models.PersonSearch;
import fr.uge.cinelog.assistant.models.Rate;
import fr.uge.cinelog.assistant.models.Recommend;
import fr.uge.cinelog.assistant.models.Remove;
import fr.uge.cinelog.assistant.models.Unknown;
import fr.uge.cinelog.title.TitleDto;
import fr.uge.cinelog.title.TitleFilter;
import fr.uge.cinelog.user.User;
import fr.uge.cinelog.user.UserRepository;
import fr.uge.cinelog.watchlist.WatchlistService;
import fr.uge.cinelog.watchlist.model.WatchlistStatus;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;


@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AssistantActionServiceTest {

    private TestApp app;
    private AssistantActionService service;
    private WatchlistService watchlist;
    private long userId;

    @BeforeAll
    void start() {
        app = new TestApp("assistantaction");
        service = app.bean(AssistantActionService.class);
        watchlist = app.bean(WatchlistService.class);
        Catalog.insert(app);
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

    private static List<String> titles(ActionResult result) {
        return result.titles().stream().map(TitleDto::title).toList();
    }

    //execute : actions sans titre

    @Test
    void helpReturnsHelpText() {
        assertTrue(service.execute(userId, new Help()).message().startsWith("Voici ce que je sais faire"));
    }

    @Test
    void unknownReturnsMessage() {
        assertEquals("Je ne peux t'aider que sur les films, les séries et ta watchlist.",
                service.execute(userId, new Unknown()).message());
    }

    @Test
    void addUnknownTitleReturnsMessage() {
        var result = service.execute(userId, new Add("Zorglub", WatchlistStatus.TO_WATCH, null));

        assertEquals("Je n'ai pas trouvé le titre : Zorglub", result.message());
    }

    @Test
    void recommendWithoutLikedTitleReturnsMessage() {
        var result = service.execute(userId, new Recommend(TitleFilter.NONE));

        assertEquals("Note des titres que tu as vus (4 ou 5 etoiles) pour que je puisse te recommander.", result.message());
    }

    //execute : PERSON 

    @Test
    void personOneMatchReturnsHisTitles() {
        var result = service.execute(userId, new PersonSearch("dicaprio"));

        assertAll(
                () -> assertEquals("Titres de Leonardo DiCaprio :", result.message()),
                () -> assertEquals(List.of("Inception"), titles(result)));
    }

    @Test
    void personSeveralMatchesReturnsChoiceMostKnownFirst() {
        var result = service.execute(userId, new PersonSearch("nolan"));
        var candidates = result.personChoices().getFirst().candidates();

        assertAll(
                () -> assertEquals("Plusieurs personnes correspondent à \"nolan\", laquelle ?", result.message()),
                () -> assertEquals("Christopher Nolan", candidates.get(0).name()),
                () -> assertEquals("Inception", candidates.get(0).knownFor().title()),
                () -> assertEquals("Jonathan Nolan", candidates.get(1).name()));
    }

    @Test
    void personUnknownReturnsMessage() {
        assertEquals("Je n'ai trouvé personne qui s'appelle Zorglub.",
                service.execute(userId, new PersonSearch("Zorglub")).message());
    }

    //choose : ADD / REMOVE / CHANGE_STATUS

    @Test
    void chooseAddAddsToWatchlist() {
        var result = service.choose(userId, new Add("Dune", WatchlistStatus.TO_WATCH, null), DUNE);

        assertAll(
                () -> assertEquals("Dune ajouté a ta watchlist.", result.message()),
                () -> assertEquals(1, watchlist.list(userId).size()));
    }

    @Test
    void chooseAddWithDateKeepsTheDate() {
        var day = LocalDate.now().minusDays(3);
        var result = service.choose(userId, new Add("Dune", WatchlistStatus.WATCHED, day), DUNE);

        var expected = "Dune ajouté a ta watchlist (vu le " + day.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ").";
        assertEquals(expected, result.message());
    }

    @Test
    void chooseAddTwiceReturnsConflictMessage() {
        service.choose(userId, new Add("Dune", WatchlistStatus.TO_WATCH, null), DUNE);

        var result = service.choose(userId, new Add("Dune", WatchlistStatus.TO_WATCH, null), DUNE);

        assertEquals("Titre déjà dans la watchlist : " + DUNE, result.message());
    }

    @Test
    void chooseRemoveRemovesFromWatchlist() {
        watchlist.add(userId, DUNE, WatchlistStatus.TO_WATCH);

        var result = service.choose(userId, new Remove("Dune"), DUNE);

        assertAll(
                () -> assertEquals("Dune retiré de ta watchlist.", result.message()),
                () -> assertTrue(watchlist.list(userId).isEmpty()));
    }

    // ---------- CLEAR ----------

    @Test
    void clearEmptiesTheWatchlist() {
        watchlist.add(userId, DUNE, WatchlistStatus.TO_WATCH);
        watchlist.add(userId, INCEPTION, WatchlistStatus.WATCHED);

        var result = service.execute(userId, new Clear());

        assertAll(
                () -> assertEquals("J'ai vidé ta watchlist (2 titres retirés).", result.message()),
                () -> assertTrue(watchlist.list(userId).isEmpty()),
                () -> assertEquals(1, result.undos().size()));
    }

    @Test
    void clearEmptyWatchlistReturnsMessage() {
        var result = service.execute(userId, new Clear());

        assertAll(
                () -> assertEquals("Ta watchlist est déjà vide.", result.message()),
                () -> assertTrue(result.undos().isEmpty()));
    }

    // Annuler remet chaque titre avec son statut et sa note
    @Test
    void undoClearPutsEverythingBack() {
        watchlist.add(userId, DUNE, WatchlistStatus.TO_WATCH);
        watchlist.add(userId, INCEPTION, WatchlistStatus.WATCHED);
        watchlist.rate(userId, INCEPTION, 4);
        var undo = service.execute(userId, new Clear()).undos().getFirst();

        service.undo(userId, undo);

        var inception = watchlist.list(userId).stream().filter(w -> w.titleId() == INCEPTION).findFirst().orElseThrow();
        assertAll(
                () -> assertEquals(2, watchlist.list(userId).size()),
                () -> assertEquals(WatchlistStatus.WATCHED, inception.status()),
                () -> assertEquals(4, inception.rating()));
    }

    @Test
    void chooseClearReturnsMessage() {
        assertEquals("Cette action ne porte pas sur un titre.", service.choose(userId, new Clear(), DUNE).message());
    }

    @Test
    void chooseRemoveAbsentReturnsMessage() {
        assertEquals("Titre absent de la watchlist : " + DUNE,
                service.choose(userId, new Remove("Dune"), DUNE).message());
    }

    @Test
    void chooseChangeStatusChangesStatus() {
        watchlist.add(userId, DUNE, WatchlistStatus.TO_WATCH);

        var result = service.choose(userId, new ChangeStatus("Dune", WatchlistStatus.WATCHING, null), DUNE);

        assertAll(
                () -> assertEquals("Dune passe en WATCHING.", result.message()),
                () -> assertEquals(WatchlistStatus.WATCHING, watchlist.list(userId).getFirst().status()));
    }

    // ---------- choose : RATE ----------

    @Test
    void chooseRateWatchedTitle() {
        watchlist.add(userId, INCEPTION, WatchlistStatus.WATCHED);

        var result = service.choose(userId, new Rate("Inception", 4), INCEPTION);

        assertAll(
                () -> assertEquals("Inception note 4/5.", result.message()),
                () -> assertEquals(4, watchlist.list(userId).getFirst().rating()));
    }

    @Test
    void chooseRateNotWatchedReturnsMessage() {
        watchlist.add(userId, INCEPTION, WatchlistStatus.TO_WATCH);

        assertEquals("Titre pas encore vu : " + INCEPTION,
                service.choose(userId, new Rate("Inception", 4), INCEPTION).message());
    }

    //choose : INFO et erreurs

    @Test
    void chooseInfoReturnsFullTitle() {
        var result = service.choose(userId, new Info("Inception"), INCEPTION);
        var title = result.titles().getFirst();

        assertAll(
                () -> assertEquals("Voici les informations sur Inception.", result.message()),
                () -> assertEquals(List.of("Sci-Fi"), title.genres()),
                () -> assertEquals(List.of("Christopher Nolan"), title.directors()));
    }

    @Test
    void chooseUnknownTitleReturnsMessage() {
        assertEquals("Titre introuvable : 999", service.choose(userId, new Info("Zorglub"), 999).message());
    }

    @Test
    void chooseActionWithoutTitleReturnsMessage() {
        assertEquals("Cette action ne porte pas sur un titre.", service.choose(userId, new Help(), DUNE).message());
    }

    //choosePerson / recommendAny

    @Test
    void choosePersonReturnsTitlesMostVotedFirst() {
        var result = service.choosePerson(CHRISTOPHER_NOLAN);

        assertAll(
                () -> assertEquals("Titres de Christopher Nolan :", result.message()),
                () -> assertEquals(List.of("Inception", "Interstellar"), titles(result)));
    }

    @Test
    void choosePersonUnknownReturnsMessage() {
        assertEquals("Personne introuvable : 999", service.choosePerson(999).message());
    }

    @Test
    void recommendAnyWithoutLikedTitleReturnsMessage() {
        assertEquals("Note des titres que tu as vus (4 ou 5 étoiles) pour que je puisse te recommander.",
                service.recommendAny(userId, TitleFilter.NONE).message());
    }
}
