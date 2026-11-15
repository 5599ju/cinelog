package fr.uge.cinelog.embedding;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.uge.cinelog.title.TitleRepository;
import fr.uge.cinelog.title.TitleSummaryDto;
import fr.uge.cinelog.title.model.Genre;
import fr.uge.cinelog.title.model.Title;

// Textes donnés au modèle et recherche par le sens.
// EmbeddingGemma attend un préfixe qui dit ce que représente le texte : sans lui, les
// vecteurs d'une question et des synopsis se comparent moins bien.
// Pas de transaction sur toute la classe : un calcul de vecteur (environ 170 ms) n'a pas besoin
// de garder une connexion à la base ouverte.
@Service
public class EmbeddingService {
	private static final String QUERY_PREFIX = "task: search result | query: ";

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
		this.engine = engine;
		this.properties = properties;
		this.index = index;
		this.titleRepository = titleRepository;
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
		var genres = title.getGenres().stream().map(Genre::getName).sorted().collect(Collectors.joining(", "));
		var text = genres.isEmpty() ? title.getSynopsis() : genres + ". " + title.getSynopsis();
		return "title: " + title.getTitle() + " | text: " + text;
	}

	// Vecteur raccourci à la taille stockée (cinelog.ai.embedding.dimensions).
	public float[] vector(String text) {
		return Vectors.truncate(engine.embed(text), properties.dimensions());
	}

	// Les max titres dont le synopsis est le plus proche de la recherche, en langage naturel.
	public List<SemanticMatch> search(String query, int max) {
		return toMatches(index.nearest(vector(QUERY_PREFIX + query.strip()), max));
	}

public List<SemanticMatch> similar(long titleId, int max) {
		return index.vectorOf(titleId)
				.map(vector -> index.nearest(vector, max + 1).stream()
						.filter(match -> match.titleId() != titleId)
						.toList())
				.map(this::toMatches)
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
