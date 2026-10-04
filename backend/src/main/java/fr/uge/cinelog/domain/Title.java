package fr.uge.cinelog.domain;

import java.util.Set;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;

@Entity
public class Title {
	@Id
	private Long id;
    private String title;
    @Enumerated(EnumType.STRING)
    private TitleType type;
    private Integer releaseYear;
    private Integer duration;
    private String synopsis;
    private String posterUrl;
    private Double imdbRating;
    private String country;
    @ManyToMany
    @JoinTable(name = "title_genre",
               joinColumns = @JoinColumn(name = "title_id"),
               inverseJoinColumns = @JoinColumn(name = "genre_id"))
    private Set<Genre> genres;
    @ManyToMany
    @JoinTable(name = "title_person",
               joinColumns = @JoinColumn(name = "title_id"),
               inverseJoinColumns = @JoinColumn(name = "person_id"))
    private Set<Person> persons;

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public TitleType getType() { return type; }
    public Integer getReleaseYear() { return releaseYear; }
    public Integer getDuration() { return duration; }
    public String getSynopsis() { return synopsis; }
    public String getPosterUrl() { return posterUrl; }
    public Double getImdbRating() { return imdbRating; }
    public String getCountry() { return country; }
    public Set<Genre> getGenres() { return genres; }
    public Set<Person> getPersons() { return persons; }
}
