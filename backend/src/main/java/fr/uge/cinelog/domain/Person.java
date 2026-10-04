package fr.uge.cinelog.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;

@Entity
public class Person {
	@Id
	private Long id;
    private String name;
    @Enumerated(EnumType.STRING)
    private PersonRole role;
    private String photoUrl;

    public Long getId() { return id; }
    public String getName() { return name; }
    public PersonRole getRole() { return role; }
    public String getPhotoUrl() { return photoUrl; }
}
