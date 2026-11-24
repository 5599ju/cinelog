package fr.uge.cinelog.title.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class TitleTypeTest {

    @Test
    void hasMovieAndSerie() {
        assertArrayEquals(new TitleType[] {TitleType.MOVIE, TitleType.SERIE}, TitleType.values());
    }

    @ParameterizedTest
    @EnumSource(TitleType.class)
    void nameGivesBackTheType(TitleType type) {
        assertEquals(type, TitleType.valueOf(type.name()));
    }

    @Test
    void unknownNameThrows() {
        assertThrows(IllegalArgumentException.class, () -> TitleType.valueOf("EPISODE"));
    }
}
