package fr.uge.cinelog.chat;

import java.util.List;
import java.util.Objects;

import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import fr.uge.cinelog.chat.ChatDto.MessageDto;
import fr.uge.cinelog.chat.model.ChatConversation;
import fr.uge.cinelog.chat.model.ChatMessage;
import fr.uge.cinelog.chat.model.ChatRole;
import fr.uge.cinelog.user.User;
import fr.uge.cinelog.user.UserRepository;

// Historique de la discussion avec l'assistant : une seule conversation par utilisateur.
@Service
@Transactional
public class ChatService {
    // Nombre de messages renvoyes par page d'historique.
    private static final int PAGE_SIZE = 50;

    private final ChatConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;
    private final UserRepository userRepository;

    public ChatService(ChatConversationRepository conversationRepository, ChatMessageRepository messageRepository,
                       UserRepository userRepository) {
        this.conversationRepository = Objects.requireNonNull(conversationRepository);
        this.messageRepository = Objects.requireNonNull(messageRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
    }

    // Renvoie l'id de la conversation de l'utilisateur, creee au premier message. 404 si l'utilisateur est inconnu.
    public long open(long userId) {
        return conversationRepository.findFirstByUser_IdOrderByIdAsc(userId)
                .orElseGet(() -> conversationRepository.save(new ChatConversation(user(userId))))
                .getId();
    }

    // Enregistre un message (texte de l'utilisateur ou reponse JSON de l'assistant) dans la conversation.
    public void save(long conversationId, ChatRole role, String content) {
        var conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Conversation inconnue : " + conversationId));
        messageRepository.save(new ChatMessage(conversation, role, content));
    }

      // GET /api/users/{userId}/history : les messages dans l'ordre d'envoi, vide si l'utilisateur n'a jamais ecrit.
    @Transactional(readOnly = true)
    public List<MessageDto> history(long userId, Long before) {
        if (before != null && before < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "before doit etre >= 1");
        }
        return conversationRepository.findFirstByUser_IdOrderByIdAsc(userId)
                .map(conversation -> page(conversation.getId(), before))
                .orElse(List.of())
                .reversed()
                .stream()
                .map(MessageDto::from)
                .toList();
    }

    // Les max derniers messages de la conversation, dans l'ordre chronologique.
    @Transactional(readOnly = true)
    public List<MessageDto> recent(long conversationId, int max) {
        return messageRepository.findByConversation_IdOrderByIdDesc(conversationId, Limit.of(max))
                .reversed()
                .stream()
                .map(MessageDto::from)
                .toList();
    }

    // Une page de messages, du plus recent au plus ancien.
    private List<ChatMessage> page(long conversationId, Long before) {
        var limit = Limit.of(PAGE_SIZE);
        if (before == null) {
            return messageRepository.findByConversation_IdOrderByIdDesc(conversationId, limit);
        }
        return messageRepository.findByConversation_IdAndIdLessThanOrderByIdDesc(conversationId, before, limit);
    }

    private User user(long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur inconnu : " + userId));
    }
}
