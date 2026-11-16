package fr.uge.cinelog.person.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

// Acteur ou réalisateur, importé d'IMDb.
@Entity
public class Person {
	@Id
	private Long id;
	private String imdbId;
	private String name;

	Person() {}

	public Long getId() {
		return id;
	}

	public String getImdbId() {
		return imdbId;
	}

	public String getName() {
		return name;
	}
}
