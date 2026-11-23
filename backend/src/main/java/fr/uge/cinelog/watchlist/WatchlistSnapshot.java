package fr.uge.cinelog.watchlist;

import java.time.LocalDateTime;

import fr.uge.cinelog.watchlist.model.WatchlistStatus;

// Etat d'un titre dans la watchlist d'un utilisateur avant une action de l'assistant
// pour pouvoir l'annuler (WatchlistService.restore)
// status null : le titre n'etait pas dans la watchlist (annuler = le retirer)
public record WatchlistSnapshot(long titleId, WatchlistStatus status, Integer rating, LocalDateTime addedAt,
		LocalDateTime watchedAt, LocalDateTime ratedAt) {

	public WatchlistSnapshot {
		if (titleId < 1) {
			throw new IllegalArgumentException("titleId doit etre >= 1");
		}
		if (status == null && (rating != null || addedAt != null || watchedAt != null || ratedAt != null)) {
			throw new IllegalArgumentException("un titre absent de la watchlist n'a ni note ni dates");
		}
		if (rating != null && (rating < 1 || rating > 5)) {
			throw new IllegalArgumentException("note entre 1 et 5 : " + rating);
		}
	}

	// Le titre n'etait pas dans la watchlist
	public static WatchlistSnapshot absent(long titleId) {
		return new WatchlistSnapshot(titleId, null, null, null, null, null);
	}

	public boolean isAbsent() {
		return status == null;
	}
}
