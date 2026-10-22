package fr.uge.cinelog.title.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

import fr.uge.cinelog.person.model.PersonRole;


class TitlePersonIdTest {

	@Test
	void keepsTitlePersonAndRole() {
		var id = new TitlePersonId(10L, 20L, PersonRole.ACTOR);
		assertEquals(10L, id.titleId());
		assertEquals(20L, id.personId());
		assertEquals(PersonRole.ACTOR, id.role());
	}

	@Test
	void sameIdsAreEqual() {
		assertEquals(new TitlePersonId(10L, 20L, PersonRole.ACTOR), new TitlePersonId(10L, 20L, PersonRole.ACTOR));
	}

	@Test
	void differentRolesAreNotEqual() {
		assertNotEquals(new TitlePersonId(10L, 20L, PersonRole.ACTOR), new TitlePersonId(10L, 20L, PersonRole.DIRECTOR));
	}
}
