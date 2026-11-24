package fr.uge.cinelog.chat.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ChatRoleTest {

    @Test
    void hasTwoRoles() {
        assertArrayEquals(new ChatRole[] {ChatRole.USER, ChatRole.ASSISTANT}, ChatRole.values());
    }

    // le nom est stocke tel quel en base ('USER', 'ASSISTANT') valueOf(name) doit redonner le role
    @ParameterizedTest
    @EnumSource(ChatRole.class)
    void nameGivesBackTheRole(ChatRole role) {
        assertEquals(role, ChatRole.valueOf(role.name()));
    }

    @Test
    void unknownNameThrows() {
        assertThrows(IllegalArgumentException.class, () -> ChatRole.valueOf("SYSTEM"));
    }
}
