package fr.uge.cinelog.user;

import fr.uge.cinelog.user.UserDto.UserResponse;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

    private static final Pattern VALID_PSEUDO = Pattern.compile("^[A-Za-z0-9_-]{3,20}$");
    private final UserRepository repository;

    public UserService(UserRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    public UserResponse register(String pseudo) {
        checkPseudo(pseudo);
        try {
            return UserResponse.from(repository.saveAndFlush(new User(pseudo)));
        } catch (DataIntegrityViolationException _) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pseudo déjà pris : " + pseudo);
        }
    }

    public UserResponse login(String pseudo) {
        checkPseudo(pseudo);
        return repository.findByPseudo(pseudo)
                .map(UserResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur inconnu : " + pseudo));
    }

    public List<UserResponse> findAll() {
        return repository.findAll().stream().map(UserResponse::from).toList();
    }

    private static void checkPseudo(String pseudo) {
        if (pseudo == null || !VALID_PSEUDO.matcher(pseudo).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Pseudo invalide : 3 à 20 caractères (lettres, chiffres, _ ou -)");
        }
    }
}