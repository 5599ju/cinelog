package fr.uge.cinelog.user;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.TestApp;
import fr.uge.cinelog.user.UserDto.UserResponse;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.dao.DataIntegrityViolationException;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UserRepositoryTest {

	private TestApp app;
	private UserRepository repository;

	@BeforeAll
	void start() {
		app = new TestApp("userrepository");
		repository = app.bean(UserRepository.class);
	}

	@AfterAll
	void stop() {
		app.close();
	}

	@BeforeEach
	void clean() {
		repository.deleteAll();
	}

	@Test
	void saveGeneratesId() {
		var saved = repository.saveAndFlush(new User("alice"));
		assertNotNull(saved.getId());
	}

	@Test
	void findByPseudoExisting() {
		var saved = repository.saveAndFlush(new User("alice"));
		var found = repository.findByPseudo("alice");

		assertTrue(found.isPresent());
		assertEquals(saved.getId(), found.get().getId());
		assertEquals("alice", found.get().getPseudo());
	}

	@Test
	void findByPseudoUnknownIsEmpty() {
		var found = repository.findByPseudo("ghost");

		assertTrue(found.isEmpty());
	}

	@Test
	void duplicatePseudoIsRejected() {
		repository.saveAndFlush(new User("alice"));
		assertThrows(DataIntegrityViolationException.class,
				() -> repository.saveAndFlush(new User("alice")));
	}

	@Test
	void userResponseFromSavedUser() {
		var saved = repository.saveAndFlush(new User("alice"));
		var response = UserResponse.from(saved);

		assertEquals(saved.getId(), response.id());
		assertEquals("alice", response.pseudo());
	}
}