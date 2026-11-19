package fr.uge.cinelog.title.model;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;

import fr.uge.cinelog.person.model.PersonRole;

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

	// Les collections ne sortent jamais de l'entité : on renvoie des copies non modifiables
	// de ce dont l'appelant a besoin (des noms), pas les Set gérés par Hibernate.

	// Noms des genres, par ordre alphabétique.
	public List<String> genreNames() {
		return genres.stream().map(Genre::getName).sorted().toList();
	}

	// Noms des personnes de ce rôle, dans l'ordre du générique IMDb (premier crédité en tête).
	public List<String> creditNames(PersonRole role) {
		return sortedCredits(role).map(c -> c.getPerson().getName()).toList();
	}

	// Ids des memes personnes, dans le meme ordre que creditNames : creditIds.get(i) est l'id de creditNames.get(i).
	public List<Long> creditIds(PersonRole role) {
		return sortedCredits(role).map(c -> c.getPerson().getId()).toList();
	}

	// Personnes de ce rôle triees dans l'ordre du générique (utilise par creditNames et creditIds).
	private Stream<TitlePerson> sortedCredits(PersonRole role) {
		Objects.requireNonNull(role);
		return credits.stream()
				.filter(c -> c.getRole() == role)
				.sorted(Comparator.comparing(TitlePerson::getOrdering, Comparator.nullsLast(Comparator.naturalOrder())));
	}

	// TMDb a déjà été interrogé pour ce titre (même s'il n'y a rien trouvé).
	public boolean isTmdbFetched() {
		return tmdbFetchedAt != null;
	}

	public void applyTmdb(String synopsis, String posterUrl, String country) {
		this.synopsis = synopsis;
		this.posterUrl = posterUrl;
		this.country = country;
		this.tmdbFetchedAt = LocalDateTime.now();
	}
}
