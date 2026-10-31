package fr.uge.cinelog.assistant.models;

import java.util.Objects;

public record Similar(String title) implements AssistantAction {
    public Similar {
        Objects.requireNonNull(title);
        if (title.isBlank()) {
            throw new IllegalArgumentException("title vide");
        }
    }
}
