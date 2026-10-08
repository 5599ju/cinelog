package fr.uge.cinelog.domain;

import java.util.Objects;

import jakarta.persistence.Embeddable;

// Clé de watchlist : (user_id, title_id).
@Embeddable
public class WatchlistId {
	private Long userId;
	private Long titleId;

	@Override
	public boolean equals(Object o) {
		return o instanceof WatchlistId other
				&& Objects.equals(userId, other.userId)
				&& Objects.equals(titleId, other.titleId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(userId, titleId);
	}
}
