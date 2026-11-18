package fr.uge.cinelog.assistant;

import fr.uge.cinelog.assistant.AssistantDto.ActionResult;
import fr.uge.cinelog.assistant.AssistantDto.AssistantRequest;
import fr.uge.cinelog.assistant.AssistantDto.AssistantResponse;
import fr.uge.cinelog.assistant.AssistantDto.ChoiceRequest;
import fr.uge.cinelog.assistant.AssistantDto.PersonChoiceRequest;
import fr.uge.cinelog.assistant.models.AssistantAction;
import fr.uge.cinelog.assistant.models.AssistantPlan;
import fr.uge.cinelog.assistant.models.Unknown;
import fr.uge.cinelog.chat.ChatDto.MessageDto;
import fr.uge.cinelog.chat.ChatService;
import fr.uge.cinelog.chat.model.ChatRole;
import fr.uge.cinelog.llm.LlmEngine;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
import java.util.stream.Collectors;


@Service
public class AssistantService {
    // Nombre de messages precedents donnes a Qwen comme contexte (3 echanges question / reponse).
    private static final int CONTEXT_MESSAGES = 6;

    // Ce qu'on relit d'une reponse enregistree en JSON pour le contexte : les phrases et les noms des titres.
    // ignoreUnknown : les autres champs du JSON (synopsis, acteurs, watchlist...) sont ignores.
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record SavedAnswer(List<String> messages, List<Named> titles) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Named(String title) {}

    private final LlmEngine llm;
    private final JsonMapper mapper;
    private final AssistantActionService actionService;
    private final ChatService chatService;
    private final String systemPrompt;
    private final String grammar;

    public AssistantService(LlmEngine llm, JsonMapper mapper, AssistantActionService actionService,
                            ChatService chatService,
                            @Value("classpath:prompts/assistant-system.txt") Resource systemPrompt,
                            @Value("classpath:prompts/assistant.gbnf") Resource grammar) {
        this.llm = Objects.requireNonNull(llm);
        this.mapper = Objects.requireNonNull(mapper);
        this.actionService = Objects.requireNonNull(actionService);
        this.chatService = Objects.requireNonNull(chatService);
        this.systemPrompt = read(systemPrompt);
        this.grammar = read(grammar);
    }

    public AssistantResponse ask(long userId, AssistantRequest request) {
        Objects.requireNonNull(request);
        var conversationId = chatService.open(userId);
        var prompt = withContext(conversationId, request.message());   // avant d'enregistrer le nouveau message
        chatService.save(conversationId, ChatRole.USER, request.message());
        var results = understand(prompt).actions().stream()
                .map(action -> actionService.execute(userId, action))
                .toList();
        return answer(conversationId, results);
    }

    public AssistantResponse choose(long userId, ChoiceRequest request) {
        Objects.requireNonNull(request);
        long conversationId = chatService.open(userId);

        AssistantAction action = request.action();
        long titleId = request.titleId();

        ActionResult result = actionService.choose(userId, action, titleId);

        List<ActionResult> results = List.of(result);

        return answer(conversationId, results);
    }

    // L'utilisateur a clique sur une des personnes proposees : la recherche PERSON est rejouee sur elle.
    public AssistantResponse choosePerson(long userId, PersonChoiceRequest request) {
        Objects.requireNonNull(request);
        long conversationId = chatService.open(userId);
        var result = actionService.choosePerson(request.personId());
        return answer(conversationId, List.of(result));
    }

    // Construit la reponse et l'enregistre en JSON dans la conversation (message ASSISTANT).
    private AssistantResponse answer(long conversationId, List<ActionResult> results) {
        var response = toResponse(results);
        chatService.save(conversationId, ChatRole.ASSISTANT, mapper.writeValueAsString(response));
        return response;
    }


    private static AssistantResponse toResponse(List<ActionResult> results) {
        return new AssistantResponse(
                results.stream().map(ActionResult::message).toList(),
                results.stream().flatMap(result -> result.titles().stream()).toList(),
                results.stream().flatMap(result -> result.choices().stream()).toList(),
                results.stream().flatMap(result -> result.watchlist().stream()).toList(),
                results.stream().flatMap(result -> result.personChoices().stream()).toList());
    }
        

    private String withContext(long conversationId, String message) {
        var lines = chatService.recent(conversationId, CONTEXT_MESSAGES).stream()
                .map(this::line)
                .collect(Collectors.joining("\n"));
        if (lines.isEmpty()) {
            return message;
        }
        return "Conversation precedente :\n" + lines + "\n\nNouveau message : " + message;
    }

    private String line(MessageDto message) {
        return switch (message.role()) {
            case USER -> "Utilisateur : " + message.content();
            case ASSISTANT -> "Assistant : " + summary(message.content());
        };
    }

    // Reponse JSON enregistree -> "Titres similaires a Inception : (Tenet, Cypher, Limitless)".
    // Les titres des fiches sont listes dans l'ordre pour que "le 2e" ait un sens.
    // Les choix ne sont pas repris : apres un clic, la reponse suivante contient deja le titre choisi.
    private String summary(String json) {
        try {
            var answer = mapper.readValue(json, SavedAnswer.class);
            var names = answer.titles().stream()
                    .map(Named::title)
                    .collect(Collectors.joining(", "));
            var text = String.join(" ", answer.messages());
            return names.isEmpty() ? text : text + " (" + names + ")";
        } catch (JacksonException e) {
            return "";
        }
    }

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