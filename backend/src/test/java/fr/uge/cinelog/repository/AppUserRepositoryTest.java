package fr.uge.cinelog.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import fr.uge.cinelog.model.AppUser;

@SpringBootTest(properties = "tmdb.enrich-on-read=false")
@Transactional
class AppUserRepositoryTest {
	@Autowired AppUserRepository appUserRepository;

	@Test
	void saveGeneratesId() {
		var user = appUserRepository.saveAndFlush(new AppUser("test-julie"));
		assertNotNull(user.getId());
	}

	@Test
	void findByPseudo() {
		var saved = appUserRepository.saveAndFlush(new AppUser("test-julie"));
		var found = appUserRepository.findByPseudo("test-julie").orElseThrow();
		assertEquals(saved.getId(), found.getId());
	}

	@Test
	void findByUnknownPseudoIsEmpty() {
		assertTrue(appUserRepository.findByPseudo("pseudo-qui-n-existe-pas").isEmpty());
	}
}
