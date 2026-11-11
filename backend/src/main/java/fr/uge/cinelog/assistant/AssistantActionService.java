package fr.uge.cinelog.assistant;

import fr.uge.cinelog.assistant.AssistantDto.ActionResult;
import fr.uge.cinelog.assistant.models.*;
import fr.uge.cinelog.embedding.EmbeddingService;
import fr.uge.cinelog.title.TitleService;
import fr.uge.cinelog.title.TitleSummaryDto;
import fr.uge.cinelog.watchlist.WatchlistService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class AssistantActionService {
    // Nombre de titres renvoyes par une recherche par description (SEARCH).
    private static final int SEARCH_RESULTS = 5;
    private final WatchlistService watchlistService;
    private final TitleService titleService;
    private final EmbeddingService embeddingService;
    private final String helpText;

    public AssistantActionService(WatchlistService watchlistService, TitleService titleService,
                                  EmbeddingService embeddingService,
                                  @Value("classpath:prompts/assistant-help.txt") Resource help) {
        this.watchlistService = Objects.requireNonNull(watchlistService);
        this.titleService = Objects.requireNonNull(titleService);
        this.embeddingService = Objects.requireNonNull(embeddingService);
        this.helpText = read(help);
    }

    public ActionResult execute(long userId, AssistantAction action) {
        Objects.requireNonNull(action);
        try {
            return switch (action) {
                case Add a -> add(userId, a);
                case Remove r -> remove(userId, r);
                case ChangeStatus c -> changeStatus(userId, c);
                case Rate r -> rate(userId, r);
                case Info i -> info(i);
                case Help _ -> ActionResult.text(helpText);
                case Search s -> search(s);
                case ListWatchlist _, Similar _, Recommend _ ->
                        ActionResult.text("Cette fonctionnalite arrive bientot.");
                case Unknown _ ->
                        ActionResult.text("Je ne peux t'aider que sur les films, les series et ta watchlist.");
            };
        } catch (ResponseStatusException e) {
            return ActionResult.text(Objects.requireNonNullElse(e.getReason(), "Action impossible."));
        } catch (IllegalArgumentException e) {
            return ActionResult.text(e.getMessage());
        }
    }

    private ActionResult add(long userId, Add action) {
        var title = findTitle(action.title());
        watchlistService.add(userId, title.id(), action.status());
        return ActionResult.text(title.title() + " ajoute a ta watchlist.");
    }

    private ActionResult remove(long userId, Remove action) {
        var title = findTitle(action.title());
        watchlistService.remove(userId, title.id());
        return ActionResult.text(title.title() + " retire de ta watchlist.");
    }

    private ActionResult changeStatus(long userId, ChangeStatus action) {
        var title = findTitle(action.title());
        watchlistService.changeStatus(userId, title.id(), action.status());
        return ActionResult.text(title.title() + " passe en " + action.status() + ".");
    }

    private ActionResult rate(long userId, Rate action) {
        var title = findTitle(action.title());
        watchlistService.rate(userId, title.id(), action.rating());
        return ActionResult.text(title.title() + " note " + action.rating() + "/5.");
    }

    private ActionResult info(Info action) {
        var summary = findTitle(action.title());
        var title = titleService.findById(summary.id())
                .orElseThrow(() -> new IllegalArgumentException("Titre introuvable : " + action.title()));
        return new ActionResult("Voici les informations sur " + summary.title() + ".", List.of(title));
    }

    private ActionResult search(Search action) {
        var titles = embeddingService.search(action.description(), SEARCH_RESULTS).stream()
                .map(match -> titleService.findById(match.title().id()))
                .flatMap(Optional::stream)
                .toList();
        if (titles.isEmpty()) {
            return ActionResult.text("Aucun titre ne correspond a cette description.");
        }
        return new ActionResult("Voici les titres qui correspondent le mieux a ta description :", titles);
    }

    private TitleSummaryDto findTitle(String name) {
        return titleService.search(name, 1).stream().findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Je n'ai pas trouve le titre : " + name));
    }

    private static String read(Resource resource) {
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8).strip();
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de lire " + resource.getDescription(), e);
        }
    }
}