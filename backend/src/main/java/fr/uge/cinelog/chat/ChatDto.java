package fr.uge.cinelog.chat;

import java.time.LocalDateTime;
import java.util.Objects;

import fr.uge.cinelog.chat.model.ChatMessage;
import fr.uge.cinelog.chat.model.ChatRole;

// Records envoyes par l'API de l'historique. Classe conteneur : jamais instanciee.
public final class ChatDto {
    private ChatDto() {
        throw new AssertionError("Classe conteneur : pas d'instance");
    }

    // Un message : content = texte (USER) ou reponse JSON complete de l'assistant (ASSISTANT).
    public record MessageDto(long id, ChatRole role, String content, LocalDateTime createdAt) {
        public MessageDto {
            Objects.requireNonNull(role, "role");
            Objects.requireNonNull(content, "content");
            Objects.requireNonNull(createdAt, "createdAt");
        }

        public static MessageDto from(ChatMessage message) {
            return new MessageDto(message.getId(), message.getRole(), message.getContent(), message.getCreatedAt());
        }
    }
}
