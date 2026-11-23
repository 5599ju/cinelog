package fr.uge.cinelog.assistant.models;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.title.TitleFilter;
import fr.uge.cinelog.title.model.TitleType;
import fr.uge.cinelog.watchlist.model.WatchlistStatus;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class AssistantActionTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    // texte JSON -> objet Java (comme AssistantService avec la reponse de Qwen)
    private AssistantAction read(String json) {
        return mapper.readValue(json, AssistantAction.class);
    }

    @Test
    void readAdd() {
        var action = read("{\"type\":\"ADD\",\"title\":\"Dune\",\"status\":\"WATCHED\",\"watchedAt\":null}");

        assertEquals(new Add("Dune", WatchlistStatus.WATCHED, null), action);
    }

    @Test
    void readRate() {
        assertEquals(new Rate("Titanic", 4), read("{\"type\":\"RATE\",\"title\":\"Titanic\",\"rating\":4}"));
    }

    @Test
    void readSearchWithFilter() {
        var action = read("""
                {"type":"SEARCH","description":"a haunted house",
                 "filter":{"titleType":"MOVIE","genre":"Horror","country":null,"fromYear":1990,"toYear":1999}}""");

        assertEquals(new Search("a haunted house", new TitleFilter(TitleType.MOVIE, "Horror", null, 1990, 1999)), action);
    }

    @Test
    void readClear() {
        assertEquals(new Clear(), read("{\"type\":\"CLEAR\"}"));
    }

    @Test
    void readHelpAndUnknown() {
        assertAll(
                () -> assertEquals(new Help(), read("{\"type\":\"HELP\"}")),
                () -> assertEquals(new Unknown(), read("{\"type\":\"UNKNOWN\"}")));
    }

    @Test
    void readUnknownTypeThrows() {
        assertThrows(RuntimeException.class, () -> read("{\"type\":\"DANCE\"}"));
    }

    @Test
    void readInvalidRatingThrows() {
        assertThrows(RuntimeException.class, () -> read("{\"type\":\"RATE\",\"title\":\"Titanic\",\"rating\":9}"));
    }
}
