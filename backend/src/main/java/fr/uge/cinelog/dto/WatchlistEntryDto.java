package fr.uge.cinelog.dto;

import java.time.LocalDateTime;

import fr.uge.cinelog.model.TitleType;
import fr.uge.cinelog.model.Watchlist;
import fr.uge.cinelog.model.WatchlistStatus;

public record WatchlistEntryDto(Long titleId, String title, TitleType type, Integer releaseYear, String posterUrl,
		WatchlistStatus status, Integer rating, LocalDateTime addedAt, LocalDateTime watchedAt,
		LocalDateTime ratedAt) {

	public static WatchlistEntryDto from(Watchlist w) {
		var t = w.getTitle();
		return new WatchlistEntryDto(t.getId(), t.getTitle(), t.getType(), t.getReleaseYear(), t.getPosterUrl(),
				w.getStatus(), w.getRating(), w.getAddedAt(), w.getWatchedAt(), w.getRatedAt());
	}
}
