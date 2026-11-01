package fr.uge.cinelog.llm;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import fr.uge.cinelog.embedding.EmbeddingService;
import fr.uge.cinelog.embedding.EmbeddingService.SemanticMatch;
import fr.uge.cinelog.title.TitleDto;
import fr.uge.cinelog.title.TitleService;

// Deux façons d'interroger Qwen, pour comparer :
//   ask  : la question seule. Qwen ne répond qu'avec ce qu'il a appris à l'entraînement.
//   chat : RAG. Les titres du catalogue les plus proches de la question (embeddings) sont
//          ajoutés au prompt, et Qwen doit répondre à partir d'eux.
// Pas de transaction : une génération prend plusieurs secondes et ne lit pas la base.
@Service
public class LlmService {
	private static final int MAX_QUESTION_LENGTH = 1000;
	// Qwen a 4096 tokens pour le prompt et la réponse (512 au plus) : 6 titres au synopsis
	// raccourci font environ 1500 tokens.
	private static final int CONTEXT_TITLES = 6;
	private static final int SYNOPSIS_MAX = 600;
	private static final int ACTORS_MAX = 3;
	// Sans grammaire : réponse en texte libre.
	private static final String FREE_TEXT = "";

	private static final String ASK_SYSTEM = """
			Tu es un assistant cinéma. Réponds en français, de façon concise.""";

	private static final String CHAT_SYSTEM = """
			Tu es l'assistant de CineLog, une application de films et séries.
			Réponds en français, en une ou deux phrases rédigées, sans recopier le format du catalogue.
			Utilise uniquement les titres du catalogue fourni dans le message : ne cite aucun autre titre.
			Si aucun titre du catalogue ne convient, dis-le simplement.""";

	// Réponse de Qwen, et titres du catalogue donnés dans le prompt (vide pour ask).
	public record Answer(String answer, List<SemanticMatch> sources) {}

	private final LlmEngine engine;
	private final EmbeddingService embeddingService;
	private final TitleService titleService;

	public LlmService(LlmEngine engine, EmbeddingService embeddingService, TitleService titleService) {
		this.engine = Objects.requireNonNull(engine);
		this.embeddingService = embeddingService;
		this.titleService = titleService;
	}

	public Answer ask(String question) {
		checkQuestion(question);
		return new Answer(engine.complete(ASK_SYSTEM, question.strip(), FREE_TEXT), List.of());
	}

	public Answer chat(String question) {
		checkQuestion(question);
		var sources = embeddingService.search(question, CONTEXT_TITLES);
		var titles = sources.stream()
				.map(s -> titleService.findById(s.title().id()))
				.flatMap(Optional::stream)
				.toList();
		var message = catalogue(titles) + "\n\nQuestion : " + question.strip();
		return new Answer(engine.complete(CHAT_SYSTEM, message, FREE_TEXT), sources);
	}

	// Les titres sous une forme compacte, une ligne par titre :
	// - The Matrix (1999, MOVIE) | Action, Sci-Fi | réal. Lana Wachowski | avec Keanu Reeves, ... | IMDb 8.7 | Synopsis
	static String catalogue(List<TitleDto> titles) {
		if (titles.isEmpty()) {
			return "Catalogue : aucun titre trouvé.";
		}
		return titles.stream().map(LlmService::line).collect(Collectors.joining("\n", "Catalogue :\n", ""));
	}

	private static String line(TitleDto t) {
		var parts = new StringBuilder("- ").append(t.title())
				.append(" (").append(t.releaseYear() == null ? "?" : t.releaseYear()).append(", ").append(t.type())
				.append(")");
		if (!t.genres().isEmpty()) {
			parts.append(" | ").append(String.join(", ", t.genres()));
		}
		if (!t.directors().isEmpty()) {
			parts.append(" | réal. ").append(String.join(", ", t.directors()));
		}
		if (!t.actors().isEmpty()) {
			parts.append(" | avec ").append(String.join(", ", t.actors().subList(0, Math.min(ACTORS_MAX, t.actors().size()))));
		}
		if (t.imdbRating() != null) {
			parts.append(" | IMDb ").append(t.imdbRating());
		}
		if (t.synopsis() != null) {
			var synopsis = t.synopsis().length() <= SYNOPSIS_MAX ? t.synopsis() : t.synopsis().substring(0, SYNOPSIS_MAX) + "...";
			parts.append(" | ").append(synopsis);
		}
		return parts.toString();
	}

	private static void checkQuestion(String question) {
		if (question == null || question.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Question obligatoire");
		}
		if (question.length() > MAX_QUESTION_LENGTH) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Question trop longue : " + MAX_QUESTION_LENGTH + " caractères au plus");
		}
	}
}
