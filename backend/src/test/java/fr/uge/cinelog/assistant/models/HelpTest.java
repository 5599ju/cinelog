package fr.uge.cinelog.assistant.models;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HelpTest {

    @Test
    void helpEqualsAnotherHelp() {
        assertAll(
                () -> assertEquals(new Help(), new Help()),
                () -> assertEquals(new Help().hashCode(), new Help().hashCode()));//egaux parce que les records leur hascode identique si valeur identique
    }

    @Test
    void helpIsNotUnknown() {
        assertNotEquals(new Help(), new Unknown());
    }
}
