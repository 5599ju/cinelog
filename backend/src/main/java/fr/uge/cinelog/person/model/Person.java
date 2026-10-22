package fr.uge.cinelog.person.model;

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

    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }
}
