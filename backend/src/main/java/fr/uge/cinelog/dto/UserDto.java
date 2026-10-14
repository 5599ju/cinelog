package fr.uge.cinelog.dto;

import fr.uge.cinelog.model.User;
import java.time.LocalDateTime;

public final class UserDto {

    private UserDto() {
        throw new AssertionError("Classe conteneur : pas d'instance");
    }

    public record PseudoRequest(String pseudo) {}

    public record UserResponse(long id, String pseudo, LocalDateTime createdAt) {

        public static UserResponse from(User user) {
            return new UserResponse(user.getId(), user.getPseudo(), user.getCreatedAt());
        }
    }
}