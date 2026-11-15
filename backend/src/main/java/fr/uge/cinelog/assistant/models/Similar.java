package fr.uge.cinelog.assistant.models;

import fr.uge.cinelog.title.model.TitleType;

import java.util.Objects;

public record Similar(String title, TitleType titleType) implements AssistantAction {
    public Similar {
        Objects.requireNonNull(title);
        if (title.isBlank()) {
            throw new IllegalArgumentException("title vide");
        }
    }
}
