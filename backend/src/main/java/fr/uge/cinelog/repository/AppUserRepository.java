package fr.uge.cinelog.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.uge.cinelog.model.AppUser;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
	Optional<AppUser> findByPseudo(String pseudo);
}
