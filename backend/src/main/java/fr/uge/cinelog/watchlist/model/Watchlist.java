package fr.uge.cinelog.watchlist.model;

import java.time.LocalDate;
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

import fr.uge.cinelog.title.model.Title;
import fr.uge.cinelog.user.User;

// Ligne de watchlist : une par couple (utilisateur, titre), avec statut, note
// personnelle et dates
@Entity
@Table(name = "watchlist")
public class Watchlist {
    private static final int RATING_MIN = 1;
    private static final int RATING_MAX = 5;

    @EmbeddedId //la PK de cette entité est un objet composé de plusieurs champs voir watchlistId
    private WatchlistId id;
    @MapsId("userId")//user c’est userId de lq table
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id") //fk1
	private User user;
    @MapsId("titleId")
    @ManyToOne(fetch = FetchType.LAZY)//Seulement au moment où tu t’en sers
    @JoinColumn(name = "title_id")//fk2
    private Title title;

	@Enumerated(EnumType.STRING)//pour convertir enum en string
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

    Watchlist() {
    }

    public Watchlist(User user, Title title, WatchlistStatus status) {
        this.user = Objects.requireNonNull(user);
        this.title = Objects.requireNonNull(title);
        this.id = new WatchlistId(user.getId(), title.getId());
        this.addedAt = LocalDateTime.now();
        applyStatus(status);
    }

    public void changeStatus(WatchlistStatus newStatus) {
        applyStatus(newStatus);
    }

    // Privée : appelée par le constructeur sans risque de "this escape" (javac -Xlint).
    private void applyStatus(WatchlistStatus newStatus) {
        this.status = Objects.requireNonNull(newStatus);
        if (newStatus != WatchlistStatus.WATCHED) {
            watchedAt = null;                    // plus "vu" : pas de date de visionnage
        } else if (watchedAt == null) {
            watchedAt = LocalDateTime.now();     // passe en "vu" : date du jour (deja vu : on garde la date)
        }
    }

    // Date de visionnage choisie par l'utilisateur (vu avant aujourd'hui), seulement pour une œuvre vue
    public void changeWatchedDate(LocalDate date) {
        Objects.requireNonNull(date);
        if (date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("date de visionnage dans le futur : " + date);
        }
        if (status != WatchlistStatus.WATCHED) {
            throw new IllegalStateException("seule une œuvre vue a une date de visionnage");
        }
        watchedAt = date.atStartOfDay();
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

    public void restore(WatchlistStatus status, Integer rating, LocalDateTime addedAt,
                        LocalDateTime watchedAt, LocalDateTime ratedAt) {
        if (rating != null && (rating < RATING_MIN || rating > RATING_MAX)) {
            throw new IllegalArgumentException("note entre " + RATING_MIN + " et " + RATING_MAX + " : " + rating);
        }
        this.status = Objects.requireNonNull(status);
        this.rating = rating;
        this.addedAt = Objects.requireNonNull(addedAt);
        this.watchedAt = watchedAt;
        this.ratedAt = ratedAt;
    }

    public Title getTitle() {
        return title;
    }

    public WatchlistStatus getStatus() {
        return status;
    }

    public Integer getRating() {
        return rating;
    }

    public LocalDateTime getAddedAt() {
        return addedAt;
    }

    public LocalDateTime getWatchedAt() {
        return watchedAt;
    }

    public LocalDateTime getRatedAt() {
        return ratedAt;
    }
}
