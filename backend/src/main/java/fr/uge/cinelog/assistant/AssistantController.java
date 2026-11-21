package fr.uge.cinelog.assistant;

import fr.uge.cinelog.assistant.AssistantDto.AssistantRequest;
import fr.uge.cinelog.assistant.AssistantDto.AssistantResponse;
import fr.uge.cinelog.assistant.AssistantDto.ChoiceRequest;
import fr.uge.cinelog.assistant.AssistantDto.PersonChoiceRequest;
import fr.uge.cinelog.assistant.AssistantDto.RecommendAnyRequest;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;

@RestController
@RequestMapping("/api/users/{userId}/assistant")
public class AssistantController {
    private final AssistantService assistantService;

    public AssistantController(AssistantService assistantService) {
        this.assistantService = Objects.requireNonNull(assistantService);
    }

    // POST /api/users/{userId}/assistant  corps : {"message":"ajoute Dune"}
    // Une reponse peut prendre plusieurs secondes (Qwen tourne sur le CPU).
    @PostMapping
    public AssistantResponse ask(@PathVariable long userId, @RequestBody AssistantRequest request) {
        return assistantService.ask(userId, request);
    }

    // POST /api/users/{userId}/assistant/choice
    // corps : {"action":{"type":"ADD","title":"Dune","status":"TO_WATCH"},"titleId":1160419}
    // Appele par le front quand l'utilisateur clique sur un des titres proposes dans choices.
    @PostMapping("/choice")
    public AssistantResponse choose(@PathVariable long userId, @RequestBody ChoiceRequest request) {
        return assistantService.choose(userId, request);
    }

    // POST /api/users/{userId}/assistant/person-choice
    // corps : {"personId":262635}
    // Appele par le front quand l'utilisateur clique sur une des personnes proposees dans personChoices.
    @PostMapping("/person-choice")
    public AssistantResponse choosePerson(@PathVariable long userId, @RequestBody PersonChoiceRequest request) {
        return assistantService.choosePerson(userId, request);
    }

    // POST /api/users/{userId}/assistant/recommend-any
    // corps : {"filter":{"titleType":null,"genre":"Romance","country":null,"fromYear":null,"toYear":null}}
    // Bouton "Ignorer" d'un choix RECOMMEND (passe l'etape) : recommande a partir de tous les films aimes.
    @PostMapping("/recommend-any")
    public AssistantResponse recommendAny(@PathVariable long userId, @RequestBody RecommendAnyRequest request) {
        return assistantService.recommendAny(userId, request);
    }
}