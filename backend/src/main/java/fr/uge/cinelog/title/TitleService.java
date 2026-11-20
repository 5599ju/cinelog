package fr.uge.cinelog.title;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import fr.uge.cinelog.person.model.PersonRole;
import fr.uge.cinelog.title.model.Title;
import fr.uge.cinelog.title.model.TitlePersonId;

// Transactional(readOnly = true): transaction en lecture seule pour éviter le dirty checking
@Service
@Transactional(readOnly = true)
public class TitleService {
	private static final int MIN_SEARCH_LENGTH = 2;
	private static final int MAX_SEARCH_RESULTS = 20;

	public record Candidates(boolean exact, List<TitleSummaryDto> titles) {
		public Candidates {
			titles = List.copyOf(titles);
		}
	}

	private final TitleRepository titleRepository;
	private final TitleNameIndex nameIndex;

	public TitleService(TitleRepository titleRepository, TitleNameIndex nameIndex) {
		this.titleRepository = Objects.requireNonNull(titleRepository);
		this.nameIndex = Objects.requireNonNull(nameIndex);
	}

	public Optional<TitleDto> findById(long id) {
		return titleRepository.findById(id).map(TitleDto::from);
	}

	// Ids des titres qui respectent le filtre (Set : contains rapide pendant la recherche par embedding).
	public Set<Long> idsMatching(TitleFilter filter) {
		Objects.requireNonNull(filter);
		return Set.copyOf(titleRepository.findIdsMatching(filter.titleType(), filter.genre(), filter.country(),
				filter.fromYear(), filter.toYear()));
	}

	public Optional<TitleSummaryDto> findSummaryById(long id) {
		return titleRepository.findById(id).map(TitleSummaryDto::from);
	}

// ici on cherche les titres exact et approximatif
	//donc si pas de titre exacte en renvoi les approx
	//si il y a un seul titre exact ET qu'il est le premier des approx (le plus connu du coup), on le renvoi cest le bon film
	//sinon on concaten les deux et envoi 5 titre pour que l'utilisateur choisit
	public Candidates candidates(String name, int max) {
		var text = name.strip(); //retire espace debut fin (trim)
		// noms cherches en memoire (TitleNameIndex), puis seuls les titres trouves sont lus en base
		var exact = summaries(nameIndex.exact(text, max));
		var approx = containing(text, max);
		if (exact.isEmpty()) {
			return new Candidates(false, approx);
		}
		if (exact.size() == 1 && exact.getFirst().equals(approx.getFirst())) {
			return new Candidates(true, exact);
		}
		var both = Stream.concat(exact.stream(), approx.stream()).distinct().limit(max).toList();
		return new Candidates(true, both);
	}

	// Titres contenant le texte, les plus votés d'abord (barre de recherche).
	public List<TitleSummaryDto> search(String text) {
		Objects.requireNonNull(text);
		if (text.strip().length() < MIN_SEARCH_LENGTH) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"La recherche doit faire au moins " + MIN_SEARCH_LENGTH + " caractères");
		}
		return containing(text, MAX_SEARCH_RESULTS);
	}

	// Tous les titres d'une personne, les plus votés d'abord, chacun avec son rôle. QUAND : fiche personne.
	// Deux requêtes rapides (titres, puis rôles) plutôt qu'une jointure que H2 exécute mal.
	public List<TitlePersonDto> creditsOf(long personId) {
		// titre -> rôles de la personne dans ce titre (EnumSet : ACTOR avant DIRECTOR, sans doublon)
		var roles = titleRepository.findCreditIdsByPerson(personId).stream()
				.collect(Collectors.groupingBy(TitlePersonId::titleId, Collectors.mapping(TitlePersonId::role,
						Collectors.toCollection(() -> EnumSet.noneOf(PersonRole.class)))));
		return titleRepository.findByPerson(personId, Limit.unlimited()).stream()
				.map(t -> new TitlePersonDto(TitleSummaryDto.from(t), List.copyOf(roles.get(t.getId()))))
				.toList();
	}

	// Les max titres les plus votés d'une personne. QUAND : action PERSON de l'assistant.
	public List<TitleSummaryDto> mostKnownTitles(long personId, int max) {
		return titleRepository.findByPerson(personId, Limit.of(max)).stream()
				.map(TitleSummaryDto::from)
				.toList();
	}

	// Titre le plus vote d'une personne, vide si elle n'a aucun titre. QUAND : choix entre homonymes (PERSON).
	public Optional<TitleSummaryDto> mostKnownTitle(long personId) {
		return mostKnownTitles(personId, 1).stream().findFirst();
	}

	private List<TitleSummaryDto> containing(String text, int max) {
		return summaries(nameIndex.containing(text, max));
	}

	// Les titres de ces ids, dans le meme ordre (findAllById ne garde pas l'ordre des ids).
	private List<TitleSummaryDto> summaries(List<Long> ids) {
		var byId = titleRepository.findAllById(ids).stream()
				.collect(Collectors.toMap(Title::getId, TitleSummaryDto::from));
		return ids.stream().map(byId::get).filter(Objects::nonNull).toList();
	}
}
