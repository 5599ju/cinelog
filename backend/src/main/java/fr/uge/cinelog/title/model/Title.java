package fr.uge.cinelog.title.model;

import java.time.LocalDateTime;
import java.util.Set;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;

@Entity
public class Title {
	@Id
	private Long id;
    private String imdbId;
    private String title;
    @Enumerated(EnumType.STRING)
    private TitleType type;
    private Integer releaseYear;
    private Integer duration;
    private Double imdbRating;
    private Long imdbVotes;
    // NULL pour un film
    private Integer episodeCount;
    // Complétés depuis TMDb (NULL après l'import IMDb)
    private String synopsis;
    private String posterUrl;
    private String country;
    // NULL = TMDb jamais interrogé
    private LocalDateTime tmdbFetchedAt;
    @ManyToMany
    @JoinTable(name = "title_genre",
               joinColumns = @JoinColumn(name = "title_id"),
               inverseJoinColumns = @JoinColumn(name = "genre_id"))
    private Set<Genre> genres;
    // Acteurs et réalisateurs, avec leur rôle (table title_person)
    @OneToMany(mappedBy = "title")
    private Set<TitlePerson> credits;

    public Long getId() { return id; }
    public String getImdbId() { return imdbId; }
    public String getTitle() { return title; }
    public TitleType getType() { return type; }
    public Integer getReleaseYear() { return releaseYear; }
    public Integer getDuration() { return duration; }
    public Double getImdbRating() { return imdbRating; }
    public Long getImdbVotes() { return imdbVotes; }
    public Integer getEpisodeCount() { return episodeCount; }
    public String getSynopsis() { return synopsis; }
    public String getPosterUrl() { return posterUrl; }
    public String getCountry() { return country; }
    public LocalDateTime getTmdbFetchedAt() { return tmdbFetchedAt; }
    public Set<Genre> getGenres() { return genres; }
    public Set<TitlePerson> getCredits() { return credits; }

    public void applyTmdb(String synopsis, String posterUrl, String country) {
    	this.synopsis = synopsis;
    	this.posterUrl = posterUrl;
    	this.country = country;
    	this.tmdbFetchedAt = LocalDateTime.now();
    }
}
