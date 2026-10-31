package fr.uge.cinelog.assistant.models;


import java.util.Objects;


public record Remove(String title) implements AssistantAction {
    public Remove {
        Objects.requireNonNull(title);
        if (title.isBlank()) {
            throw new IllegalArgumentException("title vide");
        }
        title = title.strip();
    }
}