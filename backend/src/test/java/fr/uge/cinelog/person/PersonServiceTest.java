package fr.uge.cinelog.person;

import static fr.uge.cinelog.Catalog.CHRISTOPHER_NOLAN;
import static fr.uge.cinelog.Catalog.LEONARDO_DICAPRIO;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PersonServiceTest {

    private TestApp app;
    private PersonService service;

    @BeforeAll
    void start() {
        app = new TestApp("personservice");
        service = app.bean(PersonService.class);
        Catalog.insert(app);
    }

    @AfterAll
    void stop() {
        app.close();
    }

    // ---------- findById ----------

    @Test
    void findByIdExisting() {
        var person = service.findById(CHRISTOPHER_NOLAN);

        assertTrue(person.isPresent());
        assertEquals("Christopher Nolan", person.get().name());
    }

    @Test
    void findByIdUnknownIsEmpty() {
        assertTrue(service.findById(999).isEmpty());
    }

    // ---------- findByName ----------

    @Test
    void findByNameStripsAndIgnoresCase() {
        var found = service.findByName("  leonardo DICAPRIO ");

        assertEquals(List.of(LEONARDO_DICAPRIO), found.stream().map(PersonDto::id).toList());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void findByNameBlankThrows400(String name) {
        var e = assertThrows(ResponseStatusException.class, () -> service.findByName(name));

        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
    }

    @Test
    void findByNameNullThrowsNullPointer() {
        assertThrows(NullPointerException.class, () -> service.findByName(null));
    }

    // ---------- mostKnownByNameContaining ----------

    @Test
    void mostKnownMostVotedFirst() {
        var found = service.mostKnownByNameContaining(" NOLAN ", 5);

        assertEquals(List.of("Christopher Nolan", "Jonathan Nolan"), found.stream().map(PersonDto::name).toList());
    }

    @Test
    void mostKnownKeepsAtMostMax() {
        assertEquals(1, service.mostKnownByNameContaining("nolan", 1).size());
    }
}
