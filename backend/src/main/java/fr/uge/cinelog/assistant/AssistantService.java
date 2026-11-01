package fr.uge.cinelog.assistant;

import fr.uge.cinelog.assistant.AssistantDto.AssistantResponse;
import fr.uge.cinelog.assistant.models.AssistantPlan;
import fr.uge.cinelog.assistant.models.Unknown;
import fr.uge.cinelog.llm.LlmEngine;
import fr.uge.cinelog.title.TitleDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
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
        var plan = understand(message);
        var messages = new ArrayList<String>();
        var titles = new ArrayList<TitleDto>();
        for (var action : plan.actions()) {
            var result = actionService.execute(userId, action);
            messages.add(result.message());
            titles.addAll(result.titles());
        }
        return new AssistantResponse(messages, titles);
    }

    private AssistantPlan understand(String message) {
        var json = llm.complete(systemPrompt, message, grammar);
        try {
            return mapper.readValue(json, AssistantPlan.class);
        } catch (JacksonException e) {
            return new AssistantPlan(List.of(new Unknown()));
        }
    }

    private static String read(Resource resource) {
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8).strip();
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de lire " + resource.getDescription(), e);
        }
    }
}