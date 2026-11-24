package fr.uge.cinelog.chat.model;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.user.User;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class ChatConversationTest {

    @Test
    void newConversationHasCreationDate() {
        var before = LocalDateTime.now();
        var conversation = new ChatConversation(new User("alice"));

        assertAll(
                () -> assertNull(conversation.getId()),   // id donne par la base a l'enregistrement
                () -> assertFalse(conversation.getCreatedAt().isBefore(before)));
    }

    @Test
    void nullUserThrows() {
        assertThrows(NullPointerException.class, () -> new ChatConversation(null));
    }
}
