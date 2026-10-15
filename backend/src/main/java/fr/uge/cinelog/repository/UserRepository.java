package fr.uge.cinelog.repository;

import fr.uge.cinelog.model.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByPseudo(String pseudo);
    // findAll() est déjà là hérité de JpaRepository
}