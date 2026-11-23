package fr.uge.cinelog.embedding;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import fr.uge.cinelog.title.TitleRepository;
import fr.uge.cinelog.title.TitleSummaryDto;
import fr.uge.cinelog.title.model.Title;

// Textes donnés au modèle et recherche par le sens.
// EmbeddingGemma attend un préfixe title: ... | text: ... 
@Service
public class EmbeddingService {
	private static final String QUERY_PREFIX = "task: search result | query: ";
	private static final int MIN_QUERY_LENGTH = 3;
	// Au-delà, le texte risque de dépasser le contexte du modèle (2048 tokens)
	private static final int MAX_QUERY_LENGTH = 500;
	private static final int MAX_RESULTS = 100;

	// Texte à vectoriser pour un titre.
	public record Document(long titleId, String text) {}

	// Titre trouvé par une recherche, avec sa similarité (de 0 à 1 en pratique).
	public record SemanticMatch(TitleSummaryDto title, double score) {}

	private final EmbeddingEngine engine;
	private final EmbeddingProperties properties;
	private final EmbeddingIndex index;
	private final TitleRepository titleRepository;

	public EmbeddingService(EmbeddingEngine engine, EmbeddingProperties properties, EmbeddingIndex index,
			TitleRepository titleRepository) {
		this.engine = Objects.requireNonNull(engine);
		this.properties = Objects.requireNonNull(properties);
		this.index = Objects.requireNonNull(index);
		this.titleRepository = Objects.requireNonNull(titleRepository);
	}

	// Lit les titres dans une transaction (les genres sont chargés à la demande) et rend des
	// textes prêts à vectoriser : le calcul, long, se fait ensuite hors transaction.
	@Transactional(readOnly = true)
	public List<Document> documents(List<Long> titleIds) {
		return titleRepository.findAllById(titleIds).stream()
				.map(t -> new Document(t.getId(), documentText(t)))
				.toList();
	}

	// "title: The Matrix | text: Action, Sci-Fi. Set in the 22nd century..."
	static String documentText(Title title) {
		var genres = String.join(", ", title.genreNames());
		var text = genres.isEmpty() ? title.getSynopsis() : genres + ". " + title.getSynopsis();
		return "title: " + title.getTitle() + " | text: " + text;
	}

	// Vecteur raccourci à la taille stockée (cinelog.ai.embedding.dimensions).
	public float[] vector(String text) {
		return Vectors.truncate(engine.embed(text), properties.dimensions());
	}

	// Les max titres (100 au plus) dont le synopsis est le plus proche de la recherche, en langage naturel.
	public List<SemanticMatch> search(String query, int max) {
		return search(query, max, _ -> true);
	}

	// Pareil, mais seulement parmi les titres acceptes par keep (ids qui respectent les filtres).
	public List<SemanticMatch> search(String query, int max, Predicate<Long> keep) {
		Objects.requireNonNull(query);
		var text = query.strip();
		if (text.length() < MIN_QUERY_LENGTH || text.length() > MAX_QUERY_LENGTH) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"La recherche doit faire entre " + MIN_QUERY_LENGTH + " et " + MAX_QUERY_LENGTH + " caractères");
		}
		if (max < 1) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "max doit être >= 1");
		}
		return toMatches(index.nearest(vector(QUERY_PREFIX + text), Math.min(max, MAX_RESULTS), keep));
	}

	// Les max titres les plus proches d'un titre acceptes par keep, sans lui-même
	// (vide s'il n'a pas encore de vecteur).
	public List<SemanticMatch> similar(long titleId, int max, Predicate<Long> keep) {
		return toMatches(index.similarTo(titleId, max, keep));
	}

	// DISCOVER : les max titres acceptés par keep les plus éloignés du centre des titres donnés (la watchlist),
	// bonus(titleId) ajoute a l'éloignement (1 - similarité) : popularité. Vide si aucun de ces titres n'a de vecteur.
	public List<SemanticMatch> farthestFrom(Collection<Long> titleIds, int max, Predicate<Long> keep,
			ToDoubleFunction<Long> bonus) {
		Objects.requireNonNull(titleIds);
		Objects.requireNonNull(keep);
		Objects.requireNonNull(bonus);
		if (max < 1) {
			throw new IllegalArgumentException("max doit être >= 1 : " + max);
		}
		return index.centroid(titleIds)
				.map(centre -> toMatches(index.best(centre, max, keep,
						(titleId, similarity) -> 1 - similarity + bonus.applyAsDouble(titleId))))
				.orElse(List.of());
	}

	private List<SemanticMatch> toMatches(List<EmbeddingIndex.Match> matches) {
		var titles = titleRepository.findAllById(matches.stream().map(EmbeddingIndex.Match::titleId).toList())
				.stream().collect(Collectors.toMap(Title::getId, Function.identity()));
		// findAllById ne garde pas l'ordre : on reprend celui des scores.
		return matches.stream()
				.filter(m -> titles.containsKey(m.titleId()))
				.map(m -> new SemanticMatch(TitleSummaryDto.from(titles.get(m.titleId())), m.score()))
				.toList();
	}
}
