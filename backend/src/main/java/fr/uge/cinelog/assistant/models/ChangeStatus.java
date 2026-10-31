package fr.uge.cinelog.assistant.models;

import fr.uge.cinelog.watchlist.model.WatchlistStatus;

import java.util.Objects;

public record ChangeStatus(String title, WatchlistStatus status) implements AssistantAction {
    public ChangeStatus {
        Objects.requireNonNull(title);
        Objects.requireNonNull(status);
        if (title.isBlank()) {
            throw new IllegalArgumentException("title vide");
        }
        title = title.strip();
    }
}

