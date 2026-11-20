package fr.uge.cinelog.assistant.models;

import fr.uge.cinelog.watchlist.model.WatchlistStatus;

import java.time.LocalDate;
import java.util.Objects;

// watchedAt : date de visionnage donnee par l'utilisateur ("vu le 19/11"), null sinon.
public record Add(String title, WatchlistStatus status, LocalDate watchedAt) implements AssistantAction {
    public Add {
        Objects.requireNonNull(title);
        if (title.isBlank()) {
            throw new IllegalArgumentException("title vide");
        }
        title = title.strip();
        status = Objects.requireNonNullElse(status, WatchlistStatus.TO_WATCH);
    }
}
