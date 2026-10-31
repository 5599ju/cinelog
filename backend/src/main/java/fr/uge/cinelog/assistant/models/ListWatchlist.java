package fr.uge.cinelog.assistant.models;

import fr.uge.cinelog.watchlist.model.WatchlistStatus;

import java.util.Objects;

public record ListWatchlist(WatchlistStatus status) implements AssistantAction {
    public ListWatchlist{
        Objects.requireNonNull(status);

    }
}

