package fr.uge.cinelog.person.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class PersonRoleTest {

    @Test
    void hasTwoRoles() {
        assertArrayEquals(new PersonRole[] {PersonRole.ACTOR, PersonRole.DIRECTOR}, PersonRole.values());
    }

    // le nom est stocke tel quel en base ('ACTOR', 'DIRECTOR') valueOf(name) doit redonner le role
    @ParameterizedTest
    @EnumSource(PersonRole.class)
    void nameGivesBackTheRole(PersonRole role) {
        assertEquals(role, PersonRole.valueOf(role.name()));
    }

    @Test
    void unknownNameThrows() {
        assertThrows(IllegalArgumentException.class, () -> PersonRole.valueOf("WRITER"));
    }
}
