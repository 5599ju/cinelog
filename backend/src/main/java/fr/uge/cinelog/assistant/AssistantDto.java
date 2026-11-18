package fr.uge.cinelog.assistant;

import fr.uge.cinelog.assistant.models.AssistantAction;
import fr.uge.cinelog.title.TitleDto;
import fr.uge.cinelog.title.TitleSummaryDto;
import fr.uge.cinelog.watchlist.WatchlistDto;
import java.util.List;
import java.util.Objects;

// Records echanges par l'API de l'assistant (entrees et sorties JSON), regroupes dans une seule classe.
// Classe conteneur : constructeur prive, jamais instanciee.
public final class AssistantDto {
    private AssistantDto() {throw new AssertionError("Classe conteneur : pas d'instance");}

    // ENTREE de POST /assistant : {"message":"ajoute Dune"}.
    // Une exception ici donne une erreur 400 (si corps de requete invalide).
    public record AssistantRequest(String message) {
        private static final int MAX_LENGTH = 500;

        public AssistantRequest {
            Objects.requireNonNull(message, "message");
            message = message.strip();
            if (message.isEmpty() || message.length() > MAX_LENGTH) {
                throw new IllegalArgumentException("Le message doit faire entre 1 et " + MAX_LENGTH + " caracteres");
            }
        }
    }

    // ENTREE de POST /assistant/choice, envoyee par le front quand l'utilisateur clique sur un titre propose :
    // {"action":{"type":"ADD","title":"Dune","status":"TO_WATCH"},"titleId":1160419}
    public record ChoiceRequest(AssistantAction action, long titleId) {
        public ChoiceRequest {
            Objects.requireNonNull(action, "action");
            if (titleId < 1) {
                throw new IllegalArgumentException("titleId doit etre >= 1");
            }
        }
    }

    // ENTREE de POST /assistant/person-choice, quand l'utilisateur clique sur une personne proposee :
    // {"personId":262635}
    public record PersonChoiceRequest(long personId) {
        public PersonChoiceRequest {
            if (personId < 1) {
                throw new IllegalArgumentException("personId doit etre >= 1");
            }
        }
    }

    // Une personne proposee : knownFor = son titre le plus connu (affiche + nom), pour la reconnaitre.
    public record PersonCandidate(long id, String name, TitleSummaryDto knownFor) {
        public PersonCandidate {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(knownFor, "knownFor");
        }
    }

    // SORTIE : plusieurs personnes correspondent au nom donne, l'utilisateur choisit (5 au plus).
    public record PersonChoice(List<PersonCandidate> candidates) {
        public PersonChoice {
            candidates = List.copyOf(candidates);
        }
    }

    public record Choice(AssistantAction action, List<TitleSummaryDto> candidates) {
        public Choice {
            Objects.requireNonNull(action, "action");
            candidates = List.copyOf(candidates);
        }
    }

    // SORTIE de POST /assistant et /assistant/choice (une reponse pour tout le message) :
    // - messages  : une phrase par action
    // - titles    : fiches completes a afficher (INFO, SEARCH)
    // - choices   : titres a faire choisir (doublons, titres approchants)
    // - watchlist : entrees de la watchlist (LIST)
    // List.copyOf : listes non modifiables (et NullPointerException si une liste est null).
    // - personChoices : personnes a faire choisir (homonymes, PERSON)
    public record AssistantResponse(List<String> messages, List<TitleDto> titles, List<Choice> choices,
                                    List<WatchlistDto> watchlist, List<PersonChoice> personChoices) {
        public AssistantResponse {
            messages = List.copyOf(messages);
            titles = List.copyOf(titles);
            choices = List.copyOf(choices);
            watchlist = List.copyOf(watchlist);
            personChoices = List.copyOf(personChoices);
        }
    }

    // Resultat interne d'UNE action (pas envoye tel quel au front) il est envoyé ensuite avec  AssistantService.toResponse
    // fusionne les ActionResult de toutes les actions d'un message en une AssistantResponse.
    public record ActionResult(String message, List<TitleDto> titles, List<Choice> choices,
                               List<WatchlistDto> watchlist, List<PersonChoice> personChoices) {
        public ActionResult {
            Objects.requireNonNull(message, "message");
            titles = List.copyOf(titles);
            choices = List.copyOf(choices);
            watchlist = List.copyOf(watchlist);
            personChoices = List.copyOf(personChoices);
        }

        // Resultat avec seulement un message (ADD, REMOVE, erreurs...).
        public static ActionResult text(String message) {
            return new ActionResult(message, List.of(), List.of(), List.of(), List.of());
        }

        // Resultat avec des fiches de titres a afficher (INFO, SEARCH).
        public static ActionResult withTitles(String message, List<TitleDto> titles) {
            return new ActionResult(message, titles, List.of(), List.of(), List.of());
        }

        // Resultat qui demande a l'utilisateur de choisir un titre (rien n'est execute).
        public static ActionResult choice(String message, Choice choice) {
            return new ActionResult(message, List.of(), List.of(choice), List.of(), List.of());
        }

        // Resultat avec des entrees de la watchlist (LIST).
        public static ActionResult withWatchlist(String message, List<WatchlistDto> watchlist) {
            return new ActionResult(message, List.of(), List.of(), watchlist, List.of());
        }

        // Resultat qui demande a l'utilisateur de choisir une personne parmi des homonymes (PERSON).
        public static ActionResult personChoice(String message, PersonChoice choice) {
            return new ActionResult(message, List.of(), List.of(), List.of(), List.of(choice));
        }
    }
}
