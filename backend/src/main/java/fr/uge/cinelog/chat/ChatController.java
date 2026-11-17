package fr.uge.cinelog.chat;

import java.util.List;
import java.util.Objects;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import fr.uge.cinelog.chat.ChatDto.MessageDto;

// Lecture de l'historique. Les messages sont enregistres par l'assistant (AssistantService).
@RestController
public class ChatController {
    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = Objects.requireNonNull(chatService);
    }

    // GET /api/users/{userId}/history : toute la discussion de l'utilisateur avec l'assistant
    @GetMapping("/api/users/{userId}/history")
    public List<MessageDto> history(@PathVariable long userId) {
        return chatService.history(userId);
    }
}
