package fr.uge.cinelog.chat.model;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.user.User;
import org.junit.jupiter.api.Test;

class ChatMessageTest {

    private static ChatConversation conversation() {
        return new ChatConversation(new User("alice"));
    }

    @Test
    void newMessageKeepsRoleAndContent() {
        var message = new ChatMessage(conversation(), ChatRole.USER, "ajoute Dune");

        assertAll(
                () -> assertNull(message.getId()),   // id donne par la base a l'enregistrement
                () -> assertEquals(ChatRole.USER, message.getRole()),
                () -> assertEquals("ajoute Dune", message.getContent()),
                () -> assertNotNull(message.getCreatedAt()));
    }

    @Test
    void nullArgumentsThrow() {
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new ChatMessage(null, ChatRole.USER, "x")),
                () -> assertThrows(NullPointerException.class, () -> new ChatMessage(conversation(), null, "x")),
                () -> assertThrows(NullPointerException.class, () -> new ChatMessage(conversation(), ChatRole.USER, null)));
    }
}
