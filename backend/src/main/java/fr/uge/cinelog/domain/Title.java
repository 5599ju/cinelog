package fr.uge.cinelog.domain;

import java.util.Set;

public class Title {
	private Long id;
    private String title;
    private TitleType type;
    private Integer releaseYear;
    private Integer duration;
    private String synopsis;
    private String posterUrl;
    private Double imdbRating;
    private String country;
    private Set<Genre> genres;
    private Set<Person> persons;
}
