package fr.uge.cinelog.title.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Genre {
	@Id
	private Long id;
	private String name;

	Genre() {}

	// Lu seulement par Title (même package).
	String getName() { return name; }
}
