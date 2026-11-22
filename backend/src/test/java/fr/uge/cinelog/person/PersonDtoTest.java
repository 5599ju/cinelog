package fr.uge.cinelog.person;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PersonDtoTest {

    @Test
    void keepsAllFields() {
        var dto = new PersonDto(1L, "nm0634240", "Christopher Nolan");
        assertAll(
                () -> assertEquals(1L, dto.id()),
                () -> assertEquals("nm0634240", dto.imdbId()),
                () -> assertEquals("Christopher Nolan", dto.name()));
    }

    @Test
    void fromNullThrowsNullPointer() {
        assertThrows(NullPointerException.class, () -> PersonDto.from(null));
    }
}
