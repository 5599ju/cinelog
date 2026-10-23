package fr.uge.cinelog.user;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.user.UserDto.PseudoRequest;
import fr.uge.cinelog.user.UserDto.UserResponse;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class UserDtoTest {

    @Test
    void pseudoRequestKeepsPseudo() {
        var request = new PseudoRequest("bob");
        assertEquals("bob", request.pseudo());
    }

    @Test
    void userResponseKeepsAllFields() {
        var date = LocalDateTime.of(2026, 10, 23, 22, 0);
        var response = new UserResponse(1, "bob", date);
        assertAll(
                () -> assertEquals(1, response.id()),
                () -> assertEquals("bob", response.pseudo()),
                () -> assertEquals(date, response.createdAt()));
    }

    @Test
    void fromUnsavedUserThrowsNullPointer() {
        var user = new User("bob");
        assertThrows(NullPointerException.class, () -> UserResponse.from(user));
    }
}