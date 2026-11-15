package fr.uge.cinelog.person.model;

import java.util.Objects;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Person {
	@Id
	private Long id;
    private String imdbId;
    private String name;
    private String photoUrl;     // complétée depuis TMDb

    public Long getId() { return id; }
    public String getImdbId() { return imdbId; }
    public String getName() { return name; }
    public String getPhotoUrl() { return photoUrl; }

    // Photo trouvée sur TMDb.
    public void applyTmdbPhoto(String photoUrl) { this.photoUrl = Objects.requireNonNull(photoUrl); }
}
