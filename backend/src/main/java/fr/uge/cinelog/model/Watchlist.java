package fr.uge.cinelog.model;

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
	private static final int RATING_MIN = 1;
	private static final int RATING_MAX = 5;

	@EmbeddedId
	private WatchlistId id;
	@MapsId("userId")
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id")
	private User user;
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

	Watchlist() {}

	public Watchlist(User user, Title title, WatchlistStatus status) {
		this.id = new WatchlistId();
		this.user = Objects.requireNonNull(user);
		this.title = Objects.requireNonNull(title);
		this.status = Objects.requireNonNull(status);
		this.addedAt = LocalDateTime.now();
	}

<<<<<<< HEAD
<<<<<<< HEAD
=======
>>>>>>> 425f3ef199877f1e314480d84444cd25d35a1517
	// Passer à WATCHED date le visionnage à maintenant, sauf s'il est déjà daté
	public void changeStatus(WatchlistStatus newStatus) {
		this.status = Objects.requireNonNull(newStatus);
		if (newStatus == WatchlistStatus.WATCHED && watchedAt == null) {
			watchedAt = LocalDateTime.now();
		}
	}

	// Note de 1 à 5 étoiles, seulement pour une œuvre vue
	public void rate(int stars) {
		if (stars < RATING_MIN || stars > RATING_MAX) {
			throw new IllegalArgumentException("note entre " + RATING_MIN + " et " + RATING_MAX + " : " + stars);
		}
		if (status != WatchlistStatus.WATCHED) {
			throw new IllegalStateException("on ne peut noter qu'une œuvre vue");
		}
		rating = stars;
		ratedAt = LocalDateTime.now();
	}

<<<<<<< HEAD
	// Passer à WATCHED date le visionnage à maintenant, sauf s'il est déjà daté
	public void changeStatus(WatchlistStatus newStatus) {
		this.status = Objects.requireNonNull(newStatus);
		if (newStatus == WatchlistStatus.WATCHED && watchedAt == null) {
			watchedAt = LocalDateTime.now();
		}
	}

	// Note de 1 à 5 étoiles, seulement pour une œuvre vue
	public void rate(int stars) {
		if (stars < RATING_MIN || stars > RATING_MAX) {
			throw new IllegalArgumentException("note entre " + RATING_MIN + " et " + RATING_MAX + " : " + stars);
		}
		if (status != WatchlistStatus.WATCHED) {
			throw new IllegalStateException("on ne peut noter qu'une œuvre vue");
		}
		rating = stars;
		ratedAt = LocalDateTime.now();
	}

	public User getUser() { return user; }
=======
=======
>>>>>>> 425f3ef199877f1e314480d84444cd25d35a1517
	public AppUser getUser() { return user; }
>>>>>>> origin/main
	public Title getTitle() { return title; }
	public WatchlistStatus getStatus() { return status; }
	public Integer getRating() { return rating; }
	public LocalDateTime getAddedAt() { return addedAt; }
	public LocalDateTime getWatchedAt() { return watchedAt; }
	public LocalDateTime getRatedAt() { return ratedAt; }
}
