package fr.uge.cinelog.assistant.models;

import java.util.Objects;

public record Recommend(String genre) implements AssistantAction {
    public Recommend {
        Objects.requireNonNull(genre);
        if(genre.isBlank()){
            throw new IllegalArgumentException("genre vide");
        }
    }
}
