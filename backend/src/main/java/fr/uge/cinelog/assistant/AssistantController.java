package fr.uge.cinelog.assistant;

import fr.uge.cinelog.assistant.AssistantDto.AssistantRequest;
import fr.uge.cinelog.assistant.AssistantDto.AssistantResponse;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;

@RestController
@RequestMapping("/api/users/{userId}/assistant")
public class AssistantController {
    private final AssistantService assistantService;

    public AssistantController(AssistantService assistantService) {
        this.assistantService = Objects.requireNonNull(assistantService);
    }

    @PostMapping
    public AssistantResponse ask(@PathVariable long userId, @RequestBody AssistantRequest request) {
        return assistantService.ask(userId, request.message());
    }
}