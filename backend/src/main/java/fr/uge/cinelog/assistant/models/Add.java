package fr.uge.cinelog.assistant.models;

import fr.uge.cinelog.watchlist.model.WatchlistStatus;

import java.util.Objects;

public record Add(String title, WatchlistStatus status) implements AssistantAction {
    public Add {
        Objects.requireNonNull(title);
        if (title.isBlank()) {
            throw new IllegalArgumentException("title vide");
        }
        title = title.strip();
        status = Objects.requireNonNullElse(status, WatchlistStatus.TO_WATCH);
    }
}
