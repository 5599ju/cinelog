package fr.uge.cinelog.model;

import java.util.Objects;
import java.util.Set;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;

@Entity
public class AppUser {
	private static final int PSEUDO_MAX = 50;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
    private String pseudo;
    @OneToMany(mappedBy = "user")
    private Set<Watchlist> watchlist;

    AppUser() {}

    public AppUser(String pseudo) {
    	Objects.requireNonNull(pseudo);
    	if (pseudo.isBlank() || pseudo.length() > PSEUDO_MAX) {
    		throw new IllegalArgumentException("pseudo vide ou de plus de " + PSEUDO_MAX + " caractères");
    	}
    	this.pseudo = pseudo;
    }

    public Long getId() { return id; }
    public String getPseudo() { return pseudo; }
}
