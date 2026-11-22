package fr.uge.cinelog.assistant.models;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.title.TitleFilter;
import fr.uge.cinelog.title.model.TitleType;
import org.junit.jupiter.api.Test;

class RecommendTest {

    @Test
    void recommendKeepsFilter() {
        var filter = new TitleFilter(TitleType.SERIE, null, "South Korea", null, null);

        assertEquals(filter, new Recommend(filter).filter());
    }

    @Test
    void recommendNullFilterBecomesNone() {
        assertEquals(TitleFilter.NONE, new Recommend(null).filter());
    }
}
