package fr.uge.cinelog.assistant;

import fr.uge.cinelog.assistant.AssistantDto.ActionResult;
import fr.uge.cinelog.assistant.AssistantDto.Choice;
import fr.uge.cinelog.assistant.AssistantDto.PersonCandidate;
import fr.uge.cinelog.assistant.AssistantDto.PersonChoice;
import fr.uge.cinelog.assistant.models.*;
import fr.uge.cinelog.embedding.EmbeddingService;
import fr.uge.cinelog.embedding.EmbeddingService.SemanticMatch;
import fr.uge.cinelog.person.PersonDto;
import fr.uge.cinelog.person.PersonService;
import fr.uge.cinelog.title.TitleDto;
import fr.uge.cinelog.title.TitleFilter;
import fr.uge.cinelog.title.TitleService;
import fr.uge.cinelog.title.TitleSummaryDto;
import fr.uge.cinelog.watchlist.WatchlistDto;
import fr.uge.cinelog.watchlist.WatchlistService;
import fr.uge.cinelog.watchlist.model.WatchlistStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.function.Predicate;
import java.util.function.Supplier;


@Service
public class AssistantActionService {
    // Nombre de titres renvoyes par une recherche par description (SEARCH) pour embedding.
    private static final int SEARCH_RESULTS = 5;
    // Titres proches demandes a l'embedding (deja filtres), parmi lesquels on garde les 5 mieux classes.
    private static final int SEARCH_POOL = 100;
    // Poids du bonus de popularite : rank = ressemblance + POPULARITY_WEIGHT * log10(votes).
    private static final double POPULARITY_WEIGHT = 0.02;
    // Nombre de titres proposes quand le nom donne ne suffit pas a trouver un seul titre.
    private static final int MAX_CHOICES = 5;
    // RECOMMEND 
    private static final int RECOMMENDATIONS = 5;
    private static final int MIN_LIKED_RATING = 4;
    private static final int BEST_SIMILAR = 20;

    private final WatchlistService watchlistService;
    private final TitleService titleService;
    private final EmbeddingService embeddingService;
    private final PersonService personService;
    private final String helpText;

    public AssistantActionService(WatchlistService watchlistService, TitleService titleService,
                                  EmbeddingService embeddingService, PersonService personService,
                                  @Value("classpath:prompts/assistant-help.txt") Resource help) {
        this.watchlistService = Objects.requireNonNull(watchlistService);
        this.titleService = Objects.requireNonNull(titleService);
        this.embeddingService = Objects.requireNonNull(embeddingService);
        this.personService = Objects.requireNonNull(personService);
        this.helpText = read(help);
    }

    public ActionResult execute(long userId, AssistantAction action) {
        Objects.requireNonNull(action);
        return safely(() -> switch (action) {
            case Add a -> onTitle(userId, a, a.title());
            case Remove r -> onTitle(userId, r, r.title());
            case ChangeStatus c -> onTitle(userId, c, c.title());
            case Rate r -> onTitle(userId, r, r.title());
            case Info i -> onTitle(userId, i, i.title());
            case Help _ -> ActionResult.text(helpText);
            case Search s -> search(s);
            case ListWatchlist l -> list(userId, l);
            case Similar s -> onTitle(userId, s, s.title());
            case Recommend r -> recommend(userId, r);
            case PersonSearch p -> person(p);
            case Unknown _ ->
                    ActionResult.text("Je ne peux t'aider que sur les films, les series et ta watchlist.");
        });
    }


    public ActionResult choose(long userId, AssistantAction action, long titleId) {
        Objects.requireNonNull(action);
        return safely(() -> {
            var title = titleService.findSummaryById(titleId)
                    .orElseThrow(() -> new IllegalArgumentException("Titre introuvable : " + titleId));
            return onResolvedTitle(userId, action, title);
        });
    }

    // - aucun titre                                 -> message "Je n'ai pas trouve le titre"
    // - 1 seul titre exact (et le plus connu)       -> execute l'action (onResolvedTitle)
    // - plusieurs titres (exacts ou approchants)    -> renvoie un Choice : rien n'est execute
    private ActionResult onTitle(long userId, AssistantAction action, String name) {
        var candidates = titleService.candidates(name, MAX_CHOICES);
        var titles = candidates.titles();
        if (titles.isEmpty()) {
            return ActionResult.text("Je n'ai pas trouve le titre : " + name);
        }
        if (candidates.exact() && titles.size() == 1) {
            return onResolvedTitle(userId, action, titles.getFirst());
        }
        var question = candidates.exact()
                ? "Plusieurs titres correspondent a \"" + name + "\", lequel veux-tu ?"
                : "Je n'ai pas trouve \"" + name + "\" exactement, tu parles peut-etre de :";
        return ActionResult.choice(question, new Choice(action, titles));
    }

 //quand le titre est exact on execute l'action directment
    private ActionResult onResolvedTitle(long userId, AssistantAction action, TitleSummaryDto title) {
        return switch (action) {
            case Add a -> add(userId, title, a.status());
            case Remove _ -> remove(userId, title);
            case ChangeStatus c -> changeStatus(userId, title, c.status());
            case Rate r -> rate(userId, title, r.rating());
            case Info _ -> info(title);
            case Similar s -> similar(title, s.filter());
            case Recommend r -> recommendFrom(userId, title, r.filter());
            case Help _, Search _, ListWatchlist _, PersonSearch _, Unknown _ ->
                    throw new IllegalArgumentException("Cette action ne porte pas sur un titre.");
        };
    }

    //transforme exception en actionResult pour eviter d'avoir une erreur quand l'exception remonte (500 404 .. )
    private static ActionResult safely(Supplier<ActionResult> action) {
        try {
            return action.get();
        } catch (ResponseStatusException e) {
            return ActionResult.text(Objects.requireNonNullElse(e.getReason(), "Action impossible."));
        } catch (IllegalArgumentException e) {
            return ActionResult.text(e.getMessage());
        }
    }

    // ADD : ajoute le titre a la watchlist avec le statut demande (TO_WATCH par defaut, voir Add).
    private ActionResult add(long userId, TitleSummaryDto title, WatchlistStatus status) {
        watchlistService.add(userId, title.id(), status);
        return ActionResult.text(title.title() + " ajoute a ta watchlist.");
    }

    // REMOVE : retire le titre de la watchlist (404 si absent, transforme en message par safely).
    private ActionResult remove(long userId, TitleSummaryDto title) {
        watchlistService.remove(userId, title.id());
        return ActionResult.text(title.title() + " retire de ta watchlist.");
    }

    // CHANGE_STATUS : passe le titre en TO_WATCH, WATCHING ou WATCHED.
    private ActionResult changeStatus(long userId, TitleSummaryDto title, WatchlistStatus status) {
        watchlistService.changeStatus(userId, title.id(), status);
        return ActionResult.text(title.title() + " passe en " + status + ".");
    }

    // RATE : note le titre de 1 a 5 (409 si le titre n'est pas encore vu, voir WatchlistService.rate).
    private ActionResult rate(long userId, TitleSummaryDto title, int rating) {
        watchlistService.rate(userId, title.id(), rating);
        return ActionResult.text(title.title() + " note " + rating + "/5.");
    }

    // INFO : renvoie la fiche complete du titre (TitleDto : synopsis, genres, acteurs) dans titles.
    private ActionResult info(TitleSummaryDto summary) {
        var title = titleService.findById(summary.id())
                .orElseThrow(() -> new IllegalArgumentException("Titre introuvable : " + summary.title()));
        return ActionResult.withTitles("Voici les informations sur " + summary.title() + ".", List.of(title));
    }

    // LIST : toute la watchlist (status null) ou seulement les titres d'un statut, et qui respectent le filtre.
    private ActionResult list(long userId, ListWatchlist action) {
        var status = action.status();
        var keep = allowed(action.filter());
        var entries = watchlistService.list(userId).stream()
                .filter(entry -> status == null || entry.status() == status)
                .filter(entry -> keep.test(entry.titleId()))
                .toList();
        var label = status == null ? "dans ta watchlist" : label(status);
        var message = entries.isEmpty() ? "Aucun titre " + label + "." : entries.size() + " titre(s) " + label + " :";
        return ActionResult.withWatchlist(message, entries);
    }


    private static String label(WatchlistStatus status) {
        return switch (status) {
            case TO_WATCH -> "a voir";
            case WATCHING -> "en cours";
            case WATCHED -> "vu(s)";
        };
    }

    // SEARCH : retrouve des titres a partir d'une description de leur histoire (embeddings).
      private ActionResult search(Search action) {
        var matches = embeddingService.search(action.description(), SEARCH_POOL, allowed(action.filter()));
        var titles = bestTitles(matches);
        if (titles.isEmpty()) {
            return ActionResult.text("Aucun titre ne correspond a cette description.");
        }
        return ActionResult.withTitles("Voici les titres qui correspondent le mieux a ta description :", titles);
    }

    
    // SIMILAR : les titres dont le vecteur est le plus proche de celui du titre donne.
    private ActionResult similar(TitleSummaryDto title, TitleFilter filter) {
        var titles = bestTitles(embeddingService.similar(title.id(), SEARCH_POOL, allowed(filter)));
        if (titles.isEmpty()) {
            return ActionResult.text("Je n'ai pas trouve de titres similaires a " + title.title() + ".");
        }
        return ActionResult.withTitles("Titres similaires a " + title.title() + " :", titles);
    }

    private List<TitleDto> bestTitles(List<SemanticMatch> matches) {
        return matches.stream()
                .sorted(Comparator.comparingDouble(AssistantActionService::rank).reversed())
                .limit(SEARCH_RESULTS)
                .map(match -> titleService.findById(match.title().id()))
                .flatMap(Optional::stream)
                .toList();
    }

    //moyenne entre le score du embedding et de la popularite
    // on prend le nombre de vote et si null alors on met 1 au lieu de 0 (car quand on utilisera log10(0) -infini) donc 1.
    //ensuite on prend le score de ressemblance + 0.02*(le nombre de chiffre du votes) pour faire
    //la moyenne + un bonus de popularite
    // 0.02 : petit poids pour que la popularite fasse seulement de petites differences
// et que la ressemblance (le sens) reste le critere principal
    private static double rank(SemanticMatch match) {
        var votes = Objects.requireNonNullElse(match.title().imdbVotes(), 1L);
        return match.score() + POPULARITY_WEIGHT * Math.log10(votes);
    }

   private Predicate<Long> allowed(TitleFilter filter) {
    if (filter.isEmpty()) {
        return id -> true;
    }
    var ids = titleService.idsMatching(filter);
    return id -> ids.contains(id);
}

    
    private ActionResult recommend(long userId, Recommend action) {
        var liked = watchlistService.list(userId).stream()
                .filter(entry -> entry.status() == WatchlistStatus.WATCHED)
                .filter(entry -> entry.rating() != null && entry.rating() >= MIN_LIKED_RATING)
                .collect(Collectors.toCollection(ArrayList::new));
        if (liked.isEmpty()) {
            return ActionResult.text("Note des titres que tu as vus (4 ou 5 etoiles) pour que je puisse te recommander.");
        }
        Collections.shuffle(liked, ThreadLocalRandom.current());   // melange, puis on garde les 5 premiers
        var proposed = liked.stream()
                .limit(RECOMMENDATIONS)
                .map(entry -> titleService.findSummaryById(entry.titleId()))
                .flatMap(Optional::stream)
                .toList();
        return ActionResult.choice("A partir de quel titre que tu as aime veux-tu des recommandations ?",
                new Choice(action, proposed));
    }

   private ActionResult recommendFrom(long userId, TitleSummaryDto title, TitleFilter filter) {
        var excluded = watchlistService.list(userId).stream().map(WatchlistDto::titleId).collect(Collectors.toSet());
        var keep = allowed(filter);
        var matches = embeddingService.similar(title.id(), SEARCH_POOL, id -> !excluded.contains(id) && keep.test(id));
        var best = new ArrayList<>(matches.stream()
                .sorted(Comparator.comparingDouble(AssistantActionService::rank).reversed())
                .limit(BEST_SIMILAR)
                .toList());
        Collections.shuffle(best, ThreadLocalRandom.current());
        var titles = best.stream()
                .limit(RECOMMENDATIONS)
                .map(match -> titleService.findById(match.title().id()))
                .flatMap(Optional::stream)
                .toList();
        if (titles.isEmpty()) {
            return ActionResult.text("Je n'ai trouve aucun titre a te recommander a partir de " + title.title() + ".");
        }
        return ActionResult.withTitles("Parce que tu as aime " + title.title() + ", je te recommande :", titles);
    }

    // PERSON : les personnes dont le nom contient celui donne, la plus connue d'abord (5 au plus).
    // 1 personne -> ses 5 titres les plus connus ; plusieurs -> choix ; aucune -> message.
    private ActionResult person(PersonSearch action) {
        var persons = known(personService.mostKnownByNameContaining(action.name(), MAX_CHOICES));
        if (persons.isEmpty()) {
            return ActionResult.text("Je n'ai trouve personne qui s'appelle " + action.name() + ".");
        }
        if (persons.size() == 1) {
            return personTitles(persons.getFirst().id(), persons.getFirst().name());
        }
        return ActionResult.personChoice("Plusieurs personnes correspondent a \"" + action.name()
                + "\", laquelle ?", new PersonChoice(persons));
    }

    // L'utilisateur a clique sur une des personnes proposees : on affiche ses titres.
    public ActionResult choosePerson(long personId) {
        return safely(() -> {
            var person = personService.findById(personId)
                    .orElseThrow(() -> new IllegalArgumentException("Personne introuvable : " + personId));
            return personTitles(person.id(), person.name());
        });
    }

    // Chaque personne avec son titre le plus connu (son affiche permet de la reconnaitre dans le choix).
    private List<PersonCandidate> known(List<PersonDto> persons) {
        return persons.stream()
                .map(person -> titleService.mostKnownTitle(person.id())
                .map(title -> new PersonCandidate(person.id(), person.name(), title)))
                .flatMap(Optional::stream)
                .toList();
    }

    // Les 5 titres les plus connus de la personne (acteur ou realisateur).
    private ActionResult personTitles(long personId, String name) {
        var titles = titleService.findByPerson(personId).stream()
                .limit(SEARCH_RESULTS)
                .map(title -> titleService.findById(title.id()))
                .flatMap(Optional::stream)
                .toList();
        if (titles.isEmpty()) {
            return ActionResult.text("Je n'ai trouve aucun titre pour " + name + ".");
        }
        return ActionResult.withTitles("Titres de " + name + " :", titles);
    }

    private static String read(Resource resource) {
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8).strip();
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de lire " + resource.getDescription(), e);
        }
    }
}