package fr.uge.cinelog.assistant;

import fr.uge.cinelog.assistant.AssistantDto.ActionResult;
import fr.uge.cinelog.assistant.AssistantDto.Choice;
import fr.uge.cinelog.assistant.AssistantDto.PersonCandidate;
import fr.uge.cinelog.assistant.AssistantDto.PersonChoice;
import fr.uge.cinelog.assistant.AssistantDto.Undo;
import fr.uge.cinelog.assistant.models.Add;
import fr.uge.cinelog.assistant.models.AssistantAction;
import fr.uge.cinelog.assistant.models.ChangeStatus;
import fr.uge.cinelog.assistant.models.Clear;
import fr.uge.cinelog.assistant.models.Discover;
import fr.uge.cinelog.assistant.models.Help;
import fr.uge.cinelog.assistant.models.Info;
import fr.uge.cinelog.assistant.models.PersonSearch;
import fr.uge.cinelog.assistant.models.Rate;
import fr.uge.cinelog.assistant.models.Recommend;
import fr.uge.cinelog.assistant.models.Remove;
import fr.uge.cinelog.assistant.models.Search;
import fr.uge.cinelog.assistant.models.Similar;
import fr.uge.cinelog.assistant.models.Unknown;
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
import fr.uge.cinelog.watchlist.WatchlistSnapshot;
import fr.uge.cinelog.watchlist.model.WatchlistStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.function.Predicate;
import java.util.function.Supplier;


@Service
public class AssistantActionService {
    // Nombre max de résultats renvoyés (SEARCH, SIMILAR, RECOMMEND, titres d'une personne) et choix (doublons, films aimes, homonymes)
    // montre 5 par 5 ("Autres propositions")
    private static final int MAX_RESULTS = 25;
    // Date de visionnage dans les messages : 19/11/2026
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    // Titres proches demandes a l'embedding (deja filtres), parmi lesquels on garde les MAX_RESULTS mieux classes.
    private static final int SEARCH_POOL = 100;
    // Poids du bonus de popularite : rank = ressemblance + POPULARITY_WEIGHT * log10(votes).
    private static final double POPULARITY_WEIGHT = 0.02;
    // RECOMMEND prend en compte les titres notés >= 4 par l'utilisateur
    private static final int MIN_LIKED_RATING = 4;
    // "Ignorer" se base sur MAX_SEEDS titres aimés qui sont utilisés comme point de depart
    private static final int MAX_SEEDS = 10;
    // poids du bonus de popularité pour DISCOVER, rank = eloignement + DISCOVER_POPULARITY_WEIGHT * log10(votes)
    private static final double DISCOVER_POPULARITY_WEIGHT = 0.1;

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
            case Clear _ -> clear(userId);
            case ChangeStatus c -> onTitle(userId, c, c.title());
            case Rate r -> onTitle(userId, r, r.title());
            case Info i -> onTitle(userId, i, i.title());
            case Help _ -> ActionResult.text(helpText);
            case Search s -> search(s);
            case Similar s -> onTitle(userId, s, s.title());
            case Recommend r -> recommend(userId, r);
            case Discover d -> discover(userId, d);
            case PersonSearch p -> person(p);
            case Unknown _ ->
                    ActionResult.text("Je ne peux t'aider que sur les films, les séries et ta watchlist.");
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
        var candidates = titleService.candidates(name, MAX_RESULTS);
        var titles = candidates.titles();
        if (titles.isEmpty()) {
            return ActionResult.text("Je n'ai pas trouvé le titre : " + name);
        }
        if (candidates.exact() && titles.size() == 1) {
            return onResolvedTitle(userId, action, titles.getFirst());
        }
        var question = candidates.exact()
                ? "Plusieurs titres correspondent à \"" + name + "\", lequel veux-tu ?"
                : "Je n'ai pas trouvé \"" + name + "\" exactement, tu parles peut-être de :";
        return ActionResult.choice(question, new Choice(action, titles));
    }

 //quand le titre est exact on execute l'action directment
    private ActionResult onResolvedTitle(long userId, AssistantAction action, TitleSummaryDto title) {
        return switch (action) {
            case Add a -> undoable(userId, title, "l'ajout de ", () -> add(userId, title, a.status(), a.watchedAt()));
            case Remove _ -> undoable(userId, title, "le retrait de ", () -> remove(userId, title));
            case ChangeStatus c -> undoable(userId, title, "le changement de statut de ",
                    () -> changeStatus(userId, title, c.status(), c.watchedAt()));
            case Rate r -> undoable(userId, title, "la note de ", () -> rate(userId, title, r.rating()));
            case Info _ -> info(title);
            case Similar s -> similar(title, s.filter());
            case Recommend r -> recommendFrom(userId, title, r.filter());
            case Help _, Search _, Discover _, PersonSearch _, Unknown _, Clear _ ->
                    throw new IllegalArgumentException("Cette action ne porte pas sur un titre.");
        };
    }
    
    // Si l'action echoue (exception), il n'y a rien a annuler : safely la transforme en message.
    private ActionResult undoable(long userId, TitleSummaryDto title, String what, Supplier<ActionResult> action) {
        var before = watchlistService.snapshot(userId, title.id());
        return action.get().withUndo(new Undo(what + title.title(), List.of(before)));
    }

    // Lien "Annuler" sous un message : remet chaque titre dans son etat d'avant l'action.
    public ActionResult undo(long userId, Undo undo) {
        Objects.requireNonNull(undo);
        return safely(() -> {
            for (var snapshot : undo.before()) {
                watchlistService.restore(userId, snapshot);
            }
            return ActionResult.text("J'ai annulé " + undo.label() + ".");
        });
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
    private ActionResult add(long userId, TitleSummaryDto title, WatchlistStatus status, LocalDate watchedAt) {
        watchlistService.add(userId, title.id(), status);
        return ActionResult.text(title.title() + " ajouté a ta watchlist" + watchedOn(userId, title, watchedAt) + ".");
    }

    // Date de visionnage donnee par l'utilisateur : remplace celle du jour mise par le statut WATCHED.
    private String watchedOn(long userId, TitleSummaryDto title, LocalDate watchedAt) {
        if (watchedAt == null) {
            return "";
        }
        watchlistService.changeWatchedDate(userId, title.id(), watchedAt);
        return " (vu le " + watchedAt.format(DAY) + ")";
    }

    // REMOVE : retire le titre de la watchlist (404 si absent, transforme en message par safely).
    private ActionResult remove(long userId, TitleSummaryDto title) {
        watchlistService.remove(userId, title.id());
        return ActionResult.text(title.title() + " retiré de ta watchlist.");
    }

    private ActionResult clear(long userId) {
        var before = watchlistService.list(userId).stream()
                .map(w -> new WatchlistSnapshot(w.titleId(), w.status(), w.rating(), w.addedAt(), w.watchedAt(), w.ratedAt()))
                .toList();   
        if (before.isEmpty()) {
            return ActionResult.text("Ta watchlist est déjà vide.");
        }
        watchlistService.clear(userId);
        return ActionResult.text("J'ai vidé ta watchlist (" + before.size() + " titres retirés).")
                .withUndo(new Undo("le vidage de ta watchlist", before));
    }

    // CHANGE_STATUS : passe le titre en TO_WATCH, WATCHING ou WATCHED.
    private ActionResult changeStatus(long userId, TitleSummaryDto title, WatchlistStatus status, LocalDate watchedAt) {
        watchlistService.changeStatus(userId, title.id(), status);
        return ActionResult.text(title.title() + " passe en " + status + watchedOn(userId, title, watchedAt) + ".");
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

    // SEARCH : retrouve des titres a partir d'une description de leur histoire (embeddings).
      private ActionResult search(Search action) {
        var matches = embeddingService.search(action.description(), SEARCH_POOL, allowed(action.filter()));
        var titles = bestTitles(matches);
        if (titles.isEmpty()) {
            return ActionResult.text("Aucun titre ne correspond à cette description.");
        }
        return ActionResult.withTitles("Voici les titres qui correspondent le mieux à ta description :", titles);
    }

    
    // SIMILAR : les titres dont le vecteur est le plus proche de celui du titre donne.
    private ActionResult similar(TitleSummaryDto title, TitleFilter filter) {
        var titles = bestTitles(embeddingService.similar(title.id(), SEARCH_POOL, allowed(filter)));
        if (titles.isEmpty()) {
            return ActionResult.text("Je n'ai pas trouvé de titres similaires à " + title.title() + ".");
        }
        return ActionResult.withTitles("Titres similaires à " + title.title() + " :", titles);
    }

    private List<TitleDto> bestTitles(List<SemanticMatch> matches) {
        return matches.stream()
                .sorted(Comparator.comparingDouble(AssistantActionService::rank).reversed())
                .limit(MAX_RESULTS)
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
        return match.score() + popularity(votes, POPULARITY_WEIGHT);
    }

    // Bonus de popularite, le même pour RECOMMEND / SIMILAR / SEARCH (rank) et DISCOVER : weight * log10(votes)
    // Seul le poids change (POPULARITY_WEIGHT ou DISCOVER_POPULARITY_WEIGHT)
    private static double popularity(long votes, double weight) {
        if (weight < 0) {
            throw new IllegalArgumentException("poids negatif : " + weight);
        }
        return weight * Math.log10(Math.max(1, votes));
    }

   private Predicate<Long> allowed(TitleFilter filter) {
    if (filter.isEmpty()) {
        return id -> true;
    }
    var ids = titleService.idsMatching(filter);
    return id -> ids.contains(id);
}

    
    // RECOMMEND : propose de choisir un film aime (vu avec une note >= 4) qui correspond au filtre
    // Ex. "une romance" : on ne propose que les romances aimees, pas tous les films aimes.
    // Le type (film / serie) n'est pas pris en compte ici : une romance aimee, film ou serie, est un bon depart.
    // - aucun film aime du tout         -> message
    // - aucun film aime dans le filtre  -> recommande directement a partir de tous les films aimes
    // - un seul                         -> recommande directement a partir de lui (pas de question inutile)
    // - plusieurs                       -> Choice ("Ignorer" dans le front passe l'etape, voir recommendAny)
    private ActionResult recommend(long userId, Recommend action) {
        var liked = likedTitleIds(userId);
        if (liked.isEmpty()) {
            return ActionResult.text("Note des titres que tu as vus (4 ou 5 etoiles) pour que je puisse te recommander.");
        }
        var keep = allowed(action.filter().forLikedTitles());
        var likedInFilter = liked.stream().filter(keep).collect(Collectors.toCollection(ArrayList::new));
        if (likedInFilter.isEmpty()) {
            return recommendAny(userId, action.filter());
        }
        Collections.shuffle(likedInFilter, ThreadLocalRandom.current());   // ordre different a chaque demande
        var proposed = likedInFilter.stream()
                .limit(MAX_RESULTS)
                .map(titleService::findSummaryById)
                .flatMap(Optional::stream)
                .toList();
        if (proposed.size() == 1) {
            return recommendFrom(userId, proposed.getFirst(), action.filter());
        }
        return ActionResult.choice("A partir de quel titre que tu as aimé veux-tu des recommandations ?",
                new Choice(action, proposed));
    }

    // Ids des titres vus et notés >= 4 par l'utilisateur
    private List<Long> likedTitleIds(long userId) {
        return watchlistService.list(userId).stream()
                .filter(entry -> entry.status() == WatchlistStatus.WATCHED)
                .filter(entry -> entry.rating() != null && entry.rating() >= MIN_LIKED_RATING)
                .map(WatchlistDto::titleId)
                .toList();
    }

    // L'utilisateur a cliqué sur un de ses films aimés -> recommandations à partir de ce seul film
    private ActionResult recommendFrom(long userId, TitleSummaryDto title, TitleFilter filter) {
        var titles = recommendations(userId, List.of(title.id()), filter);
        if (titles.isEmpty()) {
            return ActionResult.text("Je n'ai trouvé aucun titre à te recommander à partir de " + title.title() + ".");
        }
        return ActionResult.withTitles("Parce que tu as aimé " + title.title() + ", je te recommande" + lesserKnown(filter) + " :", titles);
    }

    // "Ignorer" sur le choix (ou aucun film aime dans le filtre) : recommandations a partir de tous les films aimés
    // public car appelé aussi par le bouton du front (POST /assistant/recommend-any)
    public ActionResult recommendAny(long userId, TitleFilter filter) {
        Objects.requireNonNull(filter);
        return safely(() -> {
            var liked = new ArrayList<>(likedTitleIds(userId));
            if (liked.isEmpty()) {
                return ActionResult.text("Note des titres que tu as vus (4 ou 5 étoiles) pour que je puisse te recommander.");
            }
            Collections.shuffle(liked, ThreadLocalRandom.current());
            var titles = recommendations(userId, liked.subList(0, Math.min(MAX_SEEDS, liked.size())), filter);
            if (titles.isEmpty()) {
                return ActionResult.text("Je n'ai trouvé aucun titre à te recommander.");
            }
            return ActionResult.withTitles("D'après les titres que tu as aimés, je te recommande" + lesserKnown(filter) + " :", titles);
        });
    }

    // Pour chaque film de depart, les titres proches (embeddings) qui respectent
    // le filtre et qui ne sont pas deja dans la watchlist. Un titre proche de plusieurs films de depart
    // garde son meilleur classement (merge). On garde les 20 mieux classes, melanges : le front en montre
    // 5 par 5, et deux demandes de suite ne donnent pas la meme premiere page.
    private List<TitleDto> recommendations(long userId, List<Long> seedIds, TitleFilter filter) {
        var excluded = watchlistService.list(userId).stream().map(WatchlistDto::titleId).collect(Collectors.toSet());
        var keep = allowed(filter);
        var best = new HashMap<Long, SemanticMatch>();
        for (var seedId : seedIds) {
            for (var match : embeddingService.similar(seedId, SEARCH_POOL, id -> !excluded.contains(id) && keep.test(id))) {
                best.merge(match.title().id(), match, (a, b) -> rank(a) >= rank(b) ? a : b);
            }
        }
        var top = new ArrayList<>(best.values().stream()
                .sorted(Comparator.comparingDouble(AssistantActionService::rank).reversed())
                .limit(MAX_RESULTS)
                .toList());
        Collections.shuffle(top, ThreadLocalRandom.current());
        return top.stream()
                .map(match -> titleService.findById(match.title().id()))
                .flatMap(Optional::stream)
                .toList();
    }

    // DISCOVER : découvrir des titres qui sont différents de ce que l'utilisateur regarde habituellement
    private ActionResult discover(long userId, Discover action) {
        var watchlist = watchlistService.list(userId).stream().map(WatchlistDto::titleId).collect(Collectors.toSet());
        if (watchlist.isEmpty()) {
            return ActionResult.text("Je ne connais pas encore tes habitudes : ajoute à ta watchlist des titres "
                    + "que tu regardes (ou importe ton historique Netflix), puis redemande-moi.");
        }
        var titles = farthestTitles(watchlist, action.filter());
        if (titles.isEmpty()) {
            return ActionResult.text("Je n'ai pas trouvé de titres différents de ce que tu regardes.");
        }
        return ActionResult.withTitles("Voici des titres" + (action.filter().lesserKnown() ? " peu connus," : "")
                + " très différents de ce que tu regardes d'habitude :", titles);
    }

    // " ces titres peu connus" dans les messages de RECOMMEND quand le filtre le demande, "" sinon
    private static String lesserKnown(TitleFilter filter) {
        return filter.lesserKnown() ? " ces titres peu connus" : "";
    }

    // Les MAX_RESULTS titres les plus éloignés de la watchlist
    private List<TitleDto> farthestTitles(Set<Long> watchlist, TitleFilter filter) {
        var keep = allowed(filter);
        // "peu connus" est dans le filtre (keep) : le bonus garde les plus connus parmi les peu connus
        var matches = embeddingService.farthestFrom(watchlist, MAX_RESULTS,
                id -> !watchlist.contains(id) && keep.test(id),
                id -> popularity(titleService.votes(id), DISCOVER_POPULARITY_WEIGHT));
        var titles = new ArrayList<>(matches.stream()
                .map(match -> titleService.findById(match.title().id()))
                .flatMap(Optional::stream)
                .toList());
        Collections.shuffle(titles, ThreadLocalRandom.current());
        return titles;
    }

    // PERSON : les personnes dont le nom contient celui donne, la plus connue d'abord (MAX_RESULTS au plus).
    // 1 personne -> ses MAX_RESULTS titres les plus connus ; plusieurs -> choix ; aucune -> message.
    private ActionResult person(PersonSearch action) {
        var persons = known(personService.mostKnownByNameContaining(action.name(), MAX_RESULTS));
        if (persons.isEmpty()) {
            return ActionResult.text("Je n'ai trouvé personne qui s'appelle " + action.name() + ".");
        }
        if (persons.size() == 1) {
            return personTitles(persons.getFirst().id(), persons.getFirst().name());
        }
        return ActionResult.personChoice("Plusieurs personnes correspondent à \"" + action.name()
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

    // Les MAX_RESULTS titres les plus connus de la personne (acteur ou realisateur).
    private ActionResult personTitles(long personId, String name) {
        var titles = titleService.mostKnownTitles(personId, MAX_RESULTS).stream()
                .map(title -> titleService.findById(title.id()))
                .flatMap(Optional::stream)
                .toList();
        if (titles.isEmpty()) {
            return ActionResult.text("Je n'ai trouvé aucun titre pour " + name + ".");
        }
        return ActionResult.withTitles("Titres de " + name + " :", titles);
    }

 public ActionResult importViewings(long userId, List<NetflixCsv.Viewing> viewings) {
        Objects.requireNonNull(viewings);
        var adds = toAdds(viewings);
        var watchedAt = watchedAtByTitle(userId);
        var report = new ImportReport();
        for (var add : adds) {
            importOne(userId, add, watchedAt, report);
        }
        return report.toResult(adds.size());
    }

    private static final class ImportReport {
        private int movies;         // films ajoutes
        private int series;         // series ajoutees
        private int alreadyThere;   // deja dans la watchlist
        private int notFound;       // introuvables dans le catalogue
        private final List<Choice> choices = new ArrayList<>();
        private final List<WatchlistSnapshot> addedIds = new ArrayList<>();   // pour "Annuler l'import"

        private void added(TitleSummaryDto title) {
            addedIds.add(WatchlistSnapshot.absent(title.id()));   // avant l'import le titre n'y etait pas
            switch (title.type()) {
                case MOVIE -> movies++;
                case SERIE -> series++;
            }
        }

        private ActionResult toResult(int total) {
            var message = "Import Netflix : " + total + " titres (une série compte pour 1).\n"
                    + (movies + series) + " ajoutés (" + movies + " films, " + series + " séries), "
                    + choices.size() + " à choisir, " + alreadyThere + " déjà dans ta watchlist, "
                    + notFound + " introuvables.";
            // Annuler l'import retire les titres ajoutes (pas ceux choisis ensuite : ils ont chacun leur lien)
            var undos = addedIds.isEmpty()
                    ? List.<Undo>of()
                    : List.of(new Undo("l'import Netflix (" + addedIds.size() + " titres ajoutés)", addedIds));
            return new ActionResult(message, List.of(), choices, List.of(), undos);
        }
    }

    private Map<Long, LocalDate> watchedAtByTitle(long userId) {
        var watchedAt = new HashMap<Long, LocalDate>();
        for (var entry : watchlistService.list(userId)) {
            watchedAt.put(entry.titleId(), entry.watchedAt() == null ? null : entry.watchedAt().toLocalDate());
        }
        return watchedAt;
    }

    private void importOne(long userId, Add add, Map<Long, LocalDate> watchedAt, ImportReport report) {
        var titles = titleService.exactTitles(add.title(), MAX_RESULTS);
        if (titles.isEmpty()) {
            report.notFound++;
        } else if (titles.size() > 1) {
            chooseLater(add, titles, watchedAt, report);
        } else if (watchedAt.containsKey(titles.getFirst().id())) {
            report.alreadyThere++;
        } else {
            add(userId, titles.getFirst(), add.status(), add.watchedAt());
            report.added(titles.getFirst());
        }
    }

   private static void chooseLater(Add add, List<TitleSummaryDto> titles, Map<Long, LocalDate> watchedAt,
                                    ImportReport report) {
        var alreadySeen = titles.stream()
                .map(title -> watchedAt.get(title.id()))
                .anyMatch(date -> date != null && !date.isBefore(add.watchedAt()));
        var others = titles.stream().filter(title -> !watchedAt.containsKey(title.id())).toList();
        if (alreadySeen || others.isEmpty()) {
            report.alreadyThere++;
        } else {
            report.choices.add(new Choice(add, others));
        }
    }
  private List<Add> toAdds(List<NetflixCsv.Viewing> viewings) {
        var known = new ConcurrentHashMap<String, Boolean>();   // nom -> existe dans le catalogue (deja cherche)
        var lastSeen = viewings.parallelStream()
                .collect(Collectors.toMap(viewing -> catalogName(viewing.title(), known), NetflixCsv.Viewing::date,
                        (a, b) -> a.isAfter(b) ? a : b, LinkedHashMap::new));
        return lastSeen.entrySet().stream()
                .map(entry -> new Add(entry.getKey(), WatchlistStatus.WATCHED, entry.getValue()))
                .toList();
    }

    private String catalogName(String netflixTitle, Map<String, Boolean> known) {
        var name = netflixTitle.strip();
        while (!known.computeIfAbsent(name, titleService::exists)) {
            var colon = name.lastIndexOf(':');
            if (colon <= 0) {
              return name;
            }
            name = name.substring(0, colon).strip();
        }
        return name;
    }

    private static String read(Resource resource) {
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8).strip();
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de lire " + resource.getDescription(), e);
        }
    }
}