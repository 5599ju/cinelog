package fr.uge.cinelog.title.model;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.person.model.PersonRole;
import org.junit.jupiter.api.Test;

class TitlePersonIdTest {

    @Test
    void keepsAllFields() {
        var id = new TitlePersonId(1L, 3L, PersonRole.ACTOR);
        assertAll(
                () -> assertEquals(1L, id.titleId()),
                () -> assertEquals(3L, id.personId()),
                () -> assertEquals(PersonRole.ACTOR, id.role()));
    }

    @Test
    void sameValuesAreEqual() {
        assertAll(
                () -> assertEquals(new TitlePersonId(1L, 3L, PersonRole.ACTOR), new TitlePersonId(1L, 3L, PersonRole.ACTOR)),
                () -> assertEquals(new TitlePersonId(1L, 3L, PersonRole.ACTOR).hashCode(),
                        new TitlePersonId(1L, 3L, PersonRole.ACTOR).hashCode()));
    }

    @Test
    void differentRoleIsAnotherKey() {
        assertNotEquals(new TitlePersonId(1L, 3L, PersonRole.ACTOR), new TitlePersonId(1L, 3L, PersonRole.DIRECTOR));
    }
}
