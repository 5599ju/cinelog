package fr.uge.cinelog.domain;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

// Ligne de watchlist : une par couple (utilisateur, titre), avec statut, note
// personnelle et dates.
@Entity
@Table(name = "watchlist")
public class Watchlist {
	@EmbeddedId
	private WatchlistId id;
	@MapsId("userId")
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id")
	private AppUser user;
	@MapsId("titleId")
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "title_id")
	private Title title;
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private WatchlistStatus status;
	// Note de l'utilisateur (NULL tant qu'il n'a pas noté).
	private Integer rating;
	// NOT NULL en base : renseigné à la création, Hibernate envoyant la colonne
	// même quand elle a un DEFAULT.
	@Column(nullable = false)
	private LocalDateTime addedAt;
	private LocalDateTime watchedAt;
	private LocalDateTime ratedAt;

	protected Watchlist() {}

	public Watchlist(AppUser user, Title title, WatchlistStatus status) {
		this.id = new WatchlistId();
		this.user = Objects.requireNonNull(user);
		this.title = Objects.requireNonNull(title);
		this.status = Objects.requireNonNull(status);
		this.addedAt = LocalDateTime.now();
	}

	public AppUser getUser() { return user; }
	public Title getTitle() { return title; }
	public WatchlistStatus getStatus() { return status; }
	public Integer getRating() { return rating; }
	public LocalDateTime getAddedAt() { return addedAt; }
	public LocalDateTime getWatchedAt() { return watchedAt; }
	public LocalDateTime getRatedAt() { return ratedAt; }
}
