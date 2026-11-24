package fr.uge.cinelog.assistant.models;

import java.util.Objects;

public record Rate(String title, int rating) implements AssistantAction {
    public Rate {
        Objects.requireNonNull(title);
        if(title.isBlank()){
            throw new IllegalArgumentException("title vide");
        }
        title = title.strip();
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("rating doit etre entre 1 et 5");
        }
    }
}