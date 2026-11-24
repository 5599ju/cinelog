package fr.uge.cinelog.title.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class GenreTest {

    // Genre n'a pas de setters  Hibernate le remplit depuis la base.
    // Le constructeur vide (pour Hibernate) laisse le nom a null.
    @Test
    void emptyGenreHasNoName() {
        assertNull(new Genre().getName());
    }
}
