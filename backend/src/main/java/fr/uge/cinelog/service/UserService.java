package fr.uge.cinelog.service;

import fr.uge.cinelog.dto.UserDto.UserResponse;
import fr.uge.cinelog.exception.UserExceptions;
import fr.uge.cinelog.model.User;
import fr.uge.cinelog.repository.UserRepository;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    //3 à 20 caractères lettres, chiffres, _ ou -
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
            throw new UserExceptions.PseudoTaken(pseudo);
        }
    }

    public UserResponse login(String pseudo) {
        checkPseudo(pseudo);
        return repository.findByPseudo(pseudo)
                .map(UserResponse::from)
                .orElseThrow(() -> new UserExceptions.NotFound(pseudo));
    }

    public List<UserResponse> findAll() {
        return repository.findAll().stream()
                .map(UserResponse::from)
                .toList();
    }

    private static void checkPseudo(String pseudo) {
        if (pseudo == null || !VALID_PSEUDO.matcher(pseudo).matches()) {
            throw new UserExceptions.InvalidPseudo();
        }
    }
}