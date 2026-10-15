package fr.uge.cinelog.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import fr.uge.cinelog.model.User;

@SpringBootTest(properties = "tmdb.enrich-on-read=false")
@Transactional
class UserRepositoryTest {
	@Autowired UserRepository userRepository;

	@Test
	void saveGeneratesId() {
		var user = userRepository.saveAndFlush(new User("test-julie"));
		assertNotNull(user.getId());
	}

	@Test
	void findByPseudo() {
		var saved = userRepository.saveAndFlush(new User("test-julie"));
		var found = userRepository.findByPseudo("test-julie").orElseThrow();
		assertEquals(saved.getId(), found.getId());
	}

	@Test
	void findByUnknownPseudoIsEmpty() {
		assertTrue(userRepository.findByPseudo("pseudo-qui-n-existe-pas").isEmpty());
	}
}
