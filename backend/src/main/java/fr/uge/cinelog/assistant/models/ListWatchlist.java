package fr.uge.cinelog.assistant.models;

import fr.uge.cinelog.watchlist.model.WatchlistStatus;

// status = null : veut dire toute la watchlist, sinon seulement les titres du statut choisi.
public record ListWatchlist(WatchlistStatus status) implements AssistantAction {
}
