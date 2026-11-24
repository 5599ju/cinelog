package fr.uge.cinelog.assistant.models;

import java.util.Objects;

public record Info(String title) implements AssistantAction {
    public Info {
        Objects.requireNonNull(title);
        if (title.isBlank()) {
            throw new IllegalArgumentException("title vide");
        }
        title = title.strip();
    }
}