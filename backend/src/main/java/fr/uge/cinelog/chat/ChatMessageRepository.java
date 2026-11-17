package fr.uge.cinelog.chat;

import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import fr.uge.cinelog.chat.model.ChatMessage;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    // Les derniers messages d'une conversation, du plus recent au plus ancien (limit messages au plus)
    List<ChatMessage> findByConversation_IdOrderByIdDesc(Long conversationId, Limit limit);

    // Pareil, mais seulement les messages plus anciens que beforeId ("charger plus")
    List<ChatMessage> findByConversation_IdAndIdLessThanOrderByIdDesc(Long conversationId, Long beforeId, Limit limit);
}
