package fr.uge.cinelog.assistant;

import fr.uge.cinelog.assistant.AssistantDto.ActionResult;
import fr.uge.cinelog.assistant.AssistantDto.AssistantResponse;
import fr.uge.cinelog.assistant.AssistantDto.ChoiceRequest;
import fr.uge.cinelog.assistant.models.AssistantAction;
import fr.uge.cinelog.assistant.models.AssistantPlan;
import fr.uge.cinelog.assistant.models.Unknown;
import fr.uge.cinelog.llm.LlmEngine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;


@Service
public class AssistantService {
    private final LlmEngine llm;
    private final JsonMapper mapper;
    private final AssistantActionService actionService;
    private final String systemPrompt;
    private final String grammar;

    public AssistantService(LlmEngine llm, JsonMapper mapper, AssistantActionService actionService,
                            @Value("classpath:prompts/assistant-system.txt") Resource systemPrompt,
                            @Value("classpath:prompts/assistant.gbnf") Resource grammar) {
        this.llm = Objects.requireNonNull(llm);
        this.mapper = Objects.requireNonNull(mapper);
        this.actionService = Objects.requireNonNull(actionService);
        this.systemPrompt = read(systemPrompt);
        this.grammar = read(grammar);
    }

    public AssistantResponse ask(long userId, String message) {
        Objects.requireNonNull(message);
        var results = understand(message).actions().stream()
                .map(action -> actionService.execute(userId, action))
                .toList();
        return toResponse(results);
    }

    public AssistantResponse choose(long userId, ChoiceRequest request) {
        Objects.requireNonNull(request);

        AssistantAction action = request.action();
        long titleId = request.titleId();

        ActionResult result = actionService.choose(userId, action, titleId);

        List<ActionResult> results = List.of(result);

        return toResponse(results);
    }


    private static AssistantResponse toResponse(List<ActionResult> results) {
        return new AssistantResponse(
                results.stream().map(ActionResult::message).toList(),
                results.stream().flatMap(result -> result.titles().stream()).toList(),
                results.stream().flatMap(result -> result.choices().stream()).toList(),
                results.stream().flatMap(result -> result.watchlist().stream()).toList());
    }
        
    // Envoie le message a Qwen avec la consigne et la grammaire, puis transforme le JSON en records
    // (Jackson choisit le record grace au champ "type" et a @JsonSubTypes de AssistantAction).
    // JSON illisible on envoi une seule action Unknown plutot qu'une erreur 500.
    private AssistantPlan understand(String message) {
        var json = llm.complete(systemPrompt, message, grammar);
        try {
            return mapper.readValue(json, AssistantPlan.class);
        } catch (JacksonException e) {
            return new AssistantPlan(List.of(new Unknown()));
        }
    }

    //lire le txt
    // getdescriptinon : "Impossible de lire class path resource [prompts/assistant-help.txt]" c'est une methode Spring qui decrit un fichier
    private static String read(Resource resource) {
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8).strip();
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de lire " + resource.getDescription(), e);
        }
    }
}