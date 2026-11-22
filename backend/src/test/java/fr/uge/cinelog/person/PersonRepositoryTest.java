package fr.uge.cinelog.person;

import static fr.uge.cinelog.Catalog.CHRISTOPHER_NOLAN;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import fr.uge.cinelog.person.model.Person;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.data.domain.Limit;

// Catalog : Christopher Nolan (Inception 2,6M votes, Interstellar), Jonathan Nolan (Interstellar 2,3M votes),
// Leonardo DiCaprio (acteur d'Inception). Lecture seule : pas besoin de vider la base entre les tests.
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PersonRepositoryTest {

    private TestApp app;
    private PersonRepository repository;

    @BeforeAll
    void start() {
        app = new TestApp("personrepository");
        repository = app.bean(PersonRepository.class);
        Catalog.insert(app);
    }

    @AfterAll
    void stop() {
        app.close();
    }

    private static List<String> names(List<Person> persons) {
        return persons.stream().map(Person::getName).toList();
    }

    @Test
    void findByIdReadsAllFields() {
        var person = repository.findById(CHRISTOPHER_NOLAN).orElseThrow();
        var dto = PersonDto.from(person);
        assertAll(
                () -> assertEquals(CHRISTOPHER_NOLAN, dto.id()),
                () -> assertEquals("nm0634240", dto.imdbId()),
                () -> assertEquals("Christopher Nolan", dto.name()));
    }

    @Test
    void findByNameIgnoresCase() {
        assertEquals(List.of("Christopher Nolan"), names(repository.findByNameIgnoreCase("CHRISTOPHER nolan")));
    }

    @Test
    void findByNameNeedsTheExactName() {
        assertTrue(repository.findByNameIgnoreCase("Nolan").isEmpty());
    }

    @Test
    void containingMostKnownFirst() {
        var found = repository.findMostKnownByNameContaining("nolan", Limit.of(10));
        assertEquals(List.of("Christopher Nolan", "Jonathan Nolan"), names(found));
    }

    @Test
    void containingRespectsTheLimit() {
        var found = repository.findMostKnownByNameContaining("nolan", Limit.of(1));
        assertEquals(List.of("Christopher Nolan"), names(found));
    }

    @Test
    void containingUnknownIsEmpty() {
        assertTrue(repository.findMostKnownByNameContaining("zzz", Limit.of(10)).isEmpty());
    }
}
