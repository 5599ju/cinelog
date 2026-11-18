package fr.uge.cinelog.assistant.models;

import fr.uge.cinelog.title.TitleFilter;

import java.util.Objects;

// filter : type, genre, pays, annees des titres recommandes (absent = aucun filtre)
public record Recommend(TitleFilter filter) implements AssistantAction {
    public Recommend {
        filter = Objects.requireNonNullElse(filter, TitleFilter.NONE);
    }
}
