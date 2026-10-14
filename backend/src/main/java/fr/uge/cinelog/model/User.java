package fr.uge.cinelog.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Entity
@Table(name = "app_user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pseudo", nullable = false, unique = true, length = 50)
    private String pseudo;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    User() {}

    public User(String pseudo) {
        this.pseudo = Objects.requireNonNull(pseudo);
        this.createdAt = LocalDateTime.now(ZoneOffset.UTC); // indépendant du fuseau du serveur
    }

    public Long getId() {
        return id;
    }

    public String getPseudo() {
        return pseudo;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}