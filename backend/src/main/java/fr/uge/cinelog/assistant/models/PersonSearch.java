package fr.uge.cinelog.assistant.models;

import java.util.Objects;


public record PersonSearch(String name) implements AssistantAction {
    public PersonSearch {
        Objects.requireNonNull(name);
        if (name.isBlank()) {
            throw new IllegalArgumentException("name vide");
        }
        name = name.strip();
    }
}
