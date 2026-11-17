package fr.uge.cinelog.chat;

import java.util.List;
import java.util.Objects;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.uge.cinelog.chat.ChatDto.MessageDto;

// Lecture de l'historique. Les messages sont enregistres par l'assistant (AssistantService).
@RestController
public class ChatController {
    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = Objects.requireNonNull(chatService);
    }

    // GET /api/users/{userId}/history              : les 50 derniers messages
    // GET /api/users/{userId}/history?before=251   : les 50 messages avant le message 251 
    @GetMapping("/api/users/{userId}/history")
    public List<MessageDto> history(@PathVariable long userId, @RequestParam(required = false) Long before) {
        return chatService.history(userId, before);
    }
}
