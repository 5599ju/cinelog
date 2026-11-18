package fr.uge.cinelog.assistant.models;

import fr.uge.cinelog.title.TitleFilter;
import fr.uge.cinelog.watchlist.model.WatchlistStatus;

import java.util.Objects;

// status = null : veut dire toute la watchlist, sinon seulement les titres du statut choisi.
// filter : garde seulement les titres de la watchlist qui le respectent (absent = aucun filtre).
public record ListWatchlist(WatchlistStatus status, TitleFilter filter) implements AssistantAction {
    public ListWatchlist {
        filter = Objects.requireNonNullElse(filter, TitleFilter.NONE);
    }
}
