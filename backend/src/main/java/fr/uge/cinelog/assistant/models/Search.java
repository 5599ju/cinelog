package fr.uge.cinelog.assistant.models;

import fr.uge.cinelog.title.TitleFilter;

import java.util.Objects;

public record Search(String description, TitleFilter filter) implements AssistantAction {
    public Search {
        Objects.requireNonNull(description);
        if (description.isBlank()) {
            throw new IllegalArgumentException("description vide");
        }
        description = description.strip();
        filter = Objects.requireNonNullElse(filter, TitleFilter.NONE);
    }
}
