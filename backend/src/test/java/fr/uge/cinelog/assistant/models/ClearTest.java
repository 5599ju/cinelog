package fr.uge.cinelog.assistant.models;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ClearTest {

    @Test
    void clearEqualsAnotherClear() {
        assertAll(
                () -> assertEquals(new Clear(), new Clear()),
                () -> assertEquals(new Clear().hashCode(), new Clear().hashCode()));
    }

    @Test
    void clearIsNotHelp() {
        assertNotEquals(new Clear(), new Help());
    }
}
