package fr.uge.cinelog.assistant.models;

import fr.uge.cinelog.title.model.TitleType;

import java.util.Objects;

public record Search(String description, TitleType titleType) implements AssistantAction {
    public Search {
        Objects.requireNonNull(description);
        if (description.isBlank()) {
            throw new IllegalArgumentException("description vide");
        }
    }
}
