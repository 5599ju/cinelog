package fr.uge.cinelog.assistant;

import fr.uge.cinelog.title.TitleDto;
import java.util.List;
import java.util.Objects;

public final class AssistantDto {
    private AssistantDto() {throw new AssertionError("Classe conteneur : pas d'instance");}

    public record AssistantRequest(String message) {
        private static final int MAX_LENGTH = 500;

        public AssistantRequest {
            Objects.requireNonNull(message, "message");
            message = message.strip();
            if (message.isEmpty() || message.length() > MAX_LENGTH) {
                throw new IllegalArgumentException("Le message doit faire entre 1 et " + MAX_LENGTH + " caracteres");
            }
        }
    }

    public record AssistantResponse(List<String> messages, List<TitleDto> titles) {
        public AssistantResponse {
            Objects.requireNonNull(messages, "messages");
            Objects.requireNonNull(titles, "titles");
            messages = List.copyOf(messages);
            titles = List.copyOf(titles);
        }
    }

    public record ActionResult(String message, List<TitleDto> titles) {
        public ActionResult {
            Objects.requireNonNull(message, "message");
            Objects.requireNonNull(titles, "titles");
            titles = List.copyOf(titles);
        }

        public static ActionResult text(String message) {
            return new ActionResult(message, List.of());
        }
    }
}
