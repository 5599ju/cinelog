package fr.uge.cinelog.title;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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

	public TitleService(TitleRepository titleRepository) {
		this.titleRepository = Objects.requireNonNull(titleRepository);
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
		// Limit est un objet spring pour dire "donne-moi au plus max lignes" et le of pour creer un objet Limit au lieu de faire new
		var exact = titleRepository.findByTitleIgnoreCaseOrderByImdbVotesDesc(text, Limit.of(max)).stream()
				.map(TitleSummaryDto::from)
				.toList();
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

	// Version légère (TitleSummaryDto) : une liste, pas besoin des castings de chaque titre
	public List<TitleSummaryDto> findByPerson(long personId) {
		return titleRepository.findDistinctByCredits_Person_IdOrderByImdbVotesDesc(personId).stream()
				.map(TitleSummaryDto::from)
				.toList();
	}

	// Titre le plus vote d'une personne, vide si elle n'a aucun titre. QUAND : choix entre homonymes (PERSON).
	public Optional<TitleSummaryDto> mostKnownTitle(long personId) {
		return titleRepository.findFirstByCredits_Person_IdOrderByImdbVotesDesc(personId).map(TitleSummaryDto::from);
	}

	private List<TitleSummaryDto> containing(String text, int max) {
		return titleRepository.findByTitleContainingIgnoreCaseOrderByImdbVotesDesc(text.strip(), Limit.of(max))
				.stream().map(TitleSummaryDto::from).toList();
	}
}
