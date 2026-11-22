package fr.uge.cinelog.assistant;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.assistant.AssistantDto.ActionResult;
import fr.uge.cinelog.assistant.AssistantDto.AssistantRequest;
import fr.uge.cinelog.assistant.AssistantDto.AssistantResponse;
import fr.uge.cinelog.assistant.AssistantDto.Choice;
import fr.uge.cinelog.assistant.AssistantDto.ChoiceRequest;
import fr.uge.cinelog.assistant.AssistantDto.PersonCandidate;
import fr.uge.cinelog.assistant.AssistantDto.PersonChoice;
import fr.uge.cinelog.assistant.AssistantDto.PersonChoiceRequest;
import fr.uge.cinelog.assistant.AssistantDto.RecommendAnyRequest;
import fr.uge.cinelog.assistant.AssistantDto.Undo;
import fr.uge.cinelog.assistant.models.Help;
import fr.uge.cinelog.assistant.models.Info;
import fr.uge.cinelog.title.TitleFilter;
import fr.uge.cinelog.title.TitleSummaryDto;
import fr.uge.cinelog.title.model.TitleType;
import fr.uge.cinelog.watchlist.WatchlistSnapshot;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AssistantDtoTest {

    private static final TitleSummaryDto DUNE = new TitleSummaryDto(3L, "Dune", TitleType.MOVIE, 1984, 6.3, 200_000L, null);

    //AssistantRequest

    @Test
    void requestStripsMessage() {
        assertEquals("ajoute Dune", new AssistantRequest("  ajoute Dune  ").message());
    }

    @Test
    void request500CharactersAccepted() {
        assertEquals(500, new AssistantRequest("a".repeat(500)).message().length());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void requestBlankThrows(String message) {
        var e = assertThrows(IllegalArgumentException.class, () -> new AssistantRequest(message));

        assertEquals("Le message doit faire entre 1 et 500 caracteres", e.getMessage());
    }

    @Test
    void requestTooLongThrows() {
        assertThrows(IllegalArgumentException.class, () -> new AssistantRequest("a".repeat(501)));
    }

    @Test
    void requestNullThrows() {
        assertThrows(NullPointerException.class, () -> new AssistantRequest(null));
    }

    //ChoiceRequest / PersonChoiceRequest / RecommendAnyRequest

    @Test
    void choiceRequestKeepsActionAndTitle() {
        var request = new ChoiceRequest(new Info("Dune"), 3);

        assertAll(
                () -> assertEquals(new Info("Dune"), request.action()),
                () -> assertEquals(3, request.titleId()));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void choiceRequestInvalidTitleIdThrows(long titleId) {
        var e = assertThrows(IllegalArgumentException.class, () -> new ChoiceRequest(new Info("Dune"), titleId));

        assertEquals("titleId doit etre >= 1", e.getMessage());
    }

    @Test
    void choiceRequestNullActionThrows() {
        assertThrows(NullPointerException.class, () -> new ChoiceRequest(null, 3));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void personChoiceRequestInvalidIdThrows(long personId) {
        var e = assertThrows(IllegalArgumentException.class, () -> new PersonChoiceRequest(personId));

        assertEquals("personId doit etre >= 1", e.getMessage());
    }

    @Test
    void recommendAnyNullFilterBecomesNone() {
        assertEquals(TitleFilter.NONE, new RecommendAnyRequest(null).filter());
    }

    //Choice, PersonCandidate

    @Test
    void personCandidateNullTitleThrows() {
        assertThrows(NullPointerException.class, () -> new PersonCandidate(1, "Christopher Nolan", null));
    }

    @Test
    void choiceCopiesCandidates() {
        var candidates = new ArrayList<>(List.of(DUNE));
        var choice = new Choice(new Info("Dune"), candidates);
        candidates.clear();

        assertEquals(List.of(DUNE), choice.candidates());
    }

    @Test
    void personChoiceCandidatesAreUnmodifiable() {
        var choice = new PersonChoice(List.of(new PersonCandidate(1, "Christopher Nolan", DUNE)));

        assertThrows(UnsupportedOperationException.class, () -> choice.candidates().clear());
    }

    //AssistantResponse
    @Test
    void responseNullListThrows() {
        assertThrows(NullPointerException.class, () -> new AssistantResponse(null, List.of(), List.of(), List.of(), List.of()));
    }

    @Test
    void responseMessagesAreUnmodifiable() {
        var response = new AssistantResponse(List.of("ok"), List.of(), List.of(), List.of(), List.of());

        assertThrows(UnsupportedOperationException.class, () -> response.messages().add("ko"));
    }

    //ActionResult 

    @Test
    void textHasOnlyAMessage() {
        var result = ActionResult.text("Dune ajouté");

        assertAll(
                () -> assertEquals("Dune ajouté", result.message()),
                () -> assertTrue(result.titles().isEmpty()),
                () -> assertTrue(result.choices().isEmpty()),
                () -> assertTrue(result.personChoices().isEmpty()));
    }

    @Test
    void choiceHasOneChoice() {
        var choice = new Choice(new Help(), List.of(DUNE));
        var result = ActionResult.choice("lequel ?", choice);

        assertEquals(List.of(choice), result.choices());
    }

    @Test
    void personChoiceHasOnePersonChoice() {
        var choice = new PersonChoice(List.of(new PersonCandidate(1, "Christopher Nolan", DUNE)));
        var result = ActionResult.personChoice("laquelle ?", choice);

        assertEquals(List.of(choice), result.personChoices());
    }

    @Test
    void withUndoKeepsMessageAndAddsUndo() {
        var undo = new Undo("l'ajout de Dune", List.of(WatchlistSnapshot.absent(1)));
        var result = ActionResult.text("Dune ajouté").withUndo(undo);

        assertAll(
                () -> assertEquals("Dune ajouté", result.message()),
                () -> assertEquals(List.of(undo), result.undos()));
    }

    @Test
    void undoWithoutSnapshotThrows() {
        assertThrows(IllegalArgumentException.class, () -> new Undo("rien", List.of()));
    }

    @Test
    void resultNullMessageThrows() {
        assertThrows(NullPointerException.class, () -> ActionResult.text(null));
    }
}
