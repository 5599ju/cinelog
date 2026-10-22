package fr.uge.cinelog.watchlist.model;

import jakarta.persistence.Embeddable;

// Clé de watchlist : (user_id, title_id)
@Embeddable
public record WatchlistId(Long userId, Long titleId) {
}
