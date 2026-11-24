package fr.uge.cinelog.chat;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.chat.ChatDto.MessageDto;
import fr.uge.cinelog.chat.model.ChatConversation;
import fr.uge.cinelog.chat.model.ChatMessage;
import fr.uge.cinelog.chat.model.ChatRole;
import fr.uge.cinelog.user.User;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class ChatDtoTest {

    private static final LocalDateTime DATE = LocalDateTime.of(2026, 11, 24, 20, 0);

    @Test
    void messageDtoKeepsAllFields() {
        var dto = new MessageDto(1, ChatRole.ASSISTANT, "{\"messages\":[]}", DATE);
        assertAll(
                () -> assertEquals(1, dto.id()),
                () -> assertEquals(ChatRole.ASSISTANT, dto.role()),
                () -> assertEquals("{\"messages\":[]}", dto.content()),
                () -> assertEquals(DATE, dto.createdAt()));
    }

    @Test
    void messageDtoRejectsNull() {
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new MessageDto(1, null, "x", DATE)),
                () -> assertThrows(NullPointerException.class, () -> new MessageDto(1, ChatRole.USER, null, DATE)),
                () -> assertThrows(NullPointerException.class, () -> new MessageDto(1, ChatRole.USER, "x", null)));
    }

    @Test
    void fromUnsavedMessageThrowsNullPointer() {
        var message = new ChatMessage(new ChatConversation(new User("alice")), ChatRole.USER, "bonjour");
        assertThrows(NullPointerException.class, () -> MessageDto.from(message));
    }
}
