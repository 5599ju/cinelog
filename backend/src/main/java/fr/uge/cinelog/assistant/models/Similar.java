package fr.uge.cinelog.assistant.models;

import fr.uge.cinelog.title.TitleFilter;

import java.util.Objects;

// filter absent (null) = aucun filtre
public record Similar(String title, TitleFilter filter) implements AssistantAction {
    public Similar {
        Objects.requireNonNull(title);
        if (title.isBlank()) {
            throw new IllegalArgumentException("title vide");
        }
        title = title.strip();
        filter = Objects.requireNonNullElse(filter, TitleFilter.NONE);
    }
}
