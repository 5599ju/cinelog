package fr.uge.cinelog.watchlist;

import java.time.LocalDateTime;

import fr.uge.cinelog.title.model.TitleType;
import fr.uge.cinelog.watchlist.model.Watchlist;
import fr.uge.cinelog.watchlist.model.WatchlistStatus;


public record WatchlistDto(Long titleId, String title, TitleType type, Integer releaseYear, String posterUrl,
		WatchlistStatus status, Integer rating, LocalDateTime addedAt, LocalDateTime watchedAt,
		LocalDateTime ratedAt) {

	public static WatchlistDto from(Watchlist w) {
		var t = w.getTitle();
		return new WatchlistDto(t.getId(), t.getTitle(), t.getType(), t.getReleaseYear(), t.getPosterUrl(),
				w.getStatus(), w.getRating(), w.getAddedAt(), w.getWatchedAt(), w.getRatedAt());
	}
}
