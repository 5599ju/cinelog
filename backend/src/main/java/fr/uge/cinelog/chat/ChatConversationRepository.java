package fr.uge.cinelog.chat;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.uge.cinelog.chat.model.ChatConversation;

public interface ChatConversationRepository extends JpaRepository<ChatConversation, Long> {
    // La conversation d'un utilisateur (une seule par utilisateur ; la plus ancienne si jamais il y en a deux)
    Optional<ChatConversation> findFirstByUser_IdOrderByIdAsc(Long userId);
}
