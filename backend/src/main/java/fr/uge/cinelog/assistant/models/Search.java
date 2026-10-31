package fr.uge.cinelog.assistant.models;

import java.util.Objects;

public record Search(String description) implements AssistantAction {
    public Search {
        Objects.requireNonNull(description);
        if (description.isBlank()) {
            throw new IllegalArgumentException("description vide");
        }
    }
}
