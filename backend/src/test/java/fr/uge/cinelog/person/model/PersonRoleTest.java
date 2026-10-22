package fr.uge.cinelog.person.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PersonRoleTest {

	@Test
	void hasTwoRoles() {
		assertEquals(2, PersonRole.values().length);
	}

	@Test
	void valueOfFindsRole() {
		assertEquals(PersonRole.ACTOR, PersonRole.valueOf("ACTOR"));
		assertEquals(PersonRole.DIRECTOR, PersonRole.valueOf("DIRECTOR"));
	}
}
