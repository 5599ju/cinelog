package fr.uge.cinelog.assistant;

import fr.uge.cinelog.assistant.AssistantDto.ActionResult;
import fr.uge.cinelog.assistant.AssistantDto.AssistantRequest;
import fr.uge.cinelog.assistant.AssistantDto.AssistantResponse;
import fr.uge.cinelog.assistant.AssistantDto.ChoiceRequest;
import fr.uge.cinelog.assistant.AssistantDto.PersonChoiceRequest;
import fr.uge.cinelog.assistant.AssistantDto.RecommendAnyRequest;
import fr.uge.cinelog.assistant.AssistantDto.Undo;
import fr.uge.cinelog.assistant.models.AssistantAction;
import fr.uge.cinelog.assistant.models.AssistantPlan;
import fr.uge.cinelog.assistant.models.Unknown;
import fr.uge.cinelog.chat.ChatDto.MessageDto;
import fr.uge.cinelog.chat.ChatService;
import fr.uge.cinelog.chat.model.ChatRole;
import fr.uge.cinelog.llm.LlmEngine;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;


@Service
public class AssistantService {
    // Nombre de messages precedents donnes a Qwen comme contexte (3 echanges question / reponse).
    private static final int CONTEXT_MESSAGES = 6;

    // Ce qu'on relit d'une reponse enregistree en JSON pour le contexte : les phrases et les noms des titres.
    // ignoreUnknown : les autres champs du JSON (synopsis, acteurs...) sont ignores.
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

    // Au demarrage, Qwen lit une premiere fois le prompt systeme (~40 s) en tache de fond :
    // il reste dans le cache de llama.cpp et la premiere vraie question repond en quelques secondes.
    @EventListener(ApplicationReadyEvent.class)
    void warmUp() {
        Thread.ofVirtual().name("llm-warm-up").start(() -> llm.complete(systemPrompt, "aide", grammar));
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

    // Bouton "Ignorer" d'un choix RECOMMEND (passe l'etape) : recommandations a partir de tous les films aimes.
    public AssistantResponse recommendAny(long userId, RecommendAnyRequest request) {
        Objects.requireNonNull(request);
        long conversationId = chatService.open(userId);
        var result = actionService.recommendAny(userId, request.filter());
        return answer(conversationId, List.of(result));
    }

    // Lien "Annuler" sous un message de l'assistant : remet la watchlist comme avant cette action
    public AssistantResponse undo(long userId, Undo undo) {
        Objects.requireNonNull(undo);
        long conversationId = chatService.open(userId);
        return answer(conversationId, List.of(actionService.undo(userId, undo)));
    }

    // Import de l'historique Netflix (fichier CSV)
    public AssistantResponse importNetflix(long userId, InputStream csv) {
        Objects.requireNonNull(csv);
        var conversationId = chatService.open(userId); 
        var viewings = readNetflix(csv);
        chatService.save(conversationId, ChatRole.USER, "Import de l'historique Netflix (" + viewings.size() + " visionnages)");
        return answer(conversationId, List.of(actionService.importViewings(userId, viewings)));
    }

    // Fichier trop long -> 400 
    //  erreur de lecture -> UncheckedIOException (500)
    private static List<NetflixCsv.Viewing> readNetflix(InputStream csv) {
        try (var reader = new BufferedReader(new InputStreamReader(csv, StandardCharsets.UTF_8))) {
            return NetflixCsv.read(reader);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture du fichier Netflix impossible", e);
        }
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
                results.stream().flatMap(result -> result.personChoices().stream()).toList(),
                results.stream().flatMap(result -> result.undos().stream()).toList());
    }
        

    // La date du jour sert a Qwen pour calculer watchedAt ("hier", "le 19/11").
    // Elle est dans le message et pas dans le prompt systeme : celui-ci reste identique et donc en cache.
    private String withContext(long conversationId, String message) {
        var today = "Date du jour : " + LocalDate.now() + "\n";
        var lines = chatService.recent(conversationId, CONTEXT_MESSAGES).stream()
                .map(this::line)
                .collect(Collectors.joining("\n"));
        if (lines.isEmpty()) {
            return today + message;
        }
        return today + "Conversation precedente :\n" + lines + "\n\nNouveau message : " + message;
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
            return mapper.treeToValue(oneTitlePerAction(mapper.readTree(json)), AssistantPlan.class);
        } catch (JacksonException e) {
            return new AssistantPlan(List.of(new Unknown()));
        }
    }

    // Qwen ecrit une seule action pour plusieurs titres
    // {"type":"ADD","titles":["Dune","Alien"],...} -> {"type":"ADD","title":"Dune",...} et {"type":"ADD","title":"Alien",...}
    static JsonNode oneTitlePerAction(JsonNode plan) {
        Objects.requireNonNull(plan);
        var actions = JsonNodeFactory.instance.arrayNode();
        for (var action : plan.path("actions")) {
            if (action instanceof ObjectNode object && object.path("titles").isArray()) {
                for (var title : object.path("titles")) {
                    ObjectNode copy = object.deepCopy();
                    copy.remove("titles");
                    copy.set("title", title);
                    actions.add(copy);
                }
            } else {
                actions.add(action);
            }
        }
        var result = JsonNodeFactory.instance.objectNode();
        result.set("actions", actions);
        return result;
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