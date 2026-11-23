package fr.uge.cinelog.assistant.models;

import fr.uge.cinelog.title.TitleFilter;

import java.util.Objects;

// DISCOVER : titres differents de ce que l'utilisateur regarde (les plus eloignes de sa watchlist)
public record Discover(TitleFilter filter) implements AssistantAction {
    public Discover {
        filter = Objects.requireNonNullElse(filter, TitleFilter.NONE);
    }
}
