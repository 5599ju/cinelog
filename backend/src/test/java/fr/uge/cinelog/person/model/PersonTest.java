package fr.uge.cinelog.person.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PersonTest {

  
    @Test
    void emptyPersonHasNullFields() {
        var person = new Person();
        assertAll(
                () -> assertNull(person.getId()),
                () -> assertNull(person.getImdbId()),
                () -> assertNull(person.getName()));
    }
}
