package fr.uge.cinelog.assistant.models;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class UnknownTest {

    @Test
    void unknownEqualsAnotherUnknown() {
        assertEquals(new Unknown(), new Unknown());
    }

    @Test
    void unknownIsAnAssistantAction() {
        assertInstanceOf(AssistantAction.class, new Unknown());
    }
}
