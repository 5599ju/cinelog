package fr.uge.cinelog.chat;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.uge.cinelog.chat.model.ChatMessage;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    // Messages d'une conversation dans l'ordre d'envoi
    List<ChatMessage> findByConversation_IdOrderByIdAsc(Long conversationId);
}
