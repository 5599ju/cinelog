package fr.uge.cinelog.embedding;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

// Tous les vecteurs des titres en mémoire, pour comparer une recherche à tout le catalogue
// sans relire la base. Recherche exhaustive : un produit scalaire par titre (190 000 titres en
// 512 dimensions, environ 100 millions de multiplications, quelques dizaines de millisecondes),
// assez rapide pour ne pas avoir besoin d'un index approximatif.
@Component
public class EmbeddingIndex {
	private static final int LOAD_BATCH = 10_000;

	// Titre trouvé et sa similarité avec la recherche.
	public record Match(long titleId, double score) {}

	private final TitleEmbeddingRepository repository;
	// La tâche de fond ajoute des vecteurs pendant que des recherches lisent l'index.
	private final Map<Long, float[]> vectors = new ConcurrentHashMap<>();

	public EmbeddingIndex(TitleEmbeddingRepository repository) {
		this.repository = repository;
	}

	// Chargé une fois l'application démarrée.
	@EventListener(ApplicationReadyEvent.class)
	public void load() {
		var start = System.nanoTime();
		var lastId = 0L;
		for (var batch = repository.findByTitleIdGreaterThanOrderByTitleId(lastId, Limit.of(LOAD_BATCH));
				!batch.isEmpty();
				batch = repository.findByTitleIdGreaterThanOrderByTitleId(lastId, Limit.of(LOAD_BATCH))) {
			for (var e : batch) {
				vectors.put(e.getTitleId(), e.getVector());
			}
			lastId = batch.getLast().getTitleId();
		}
		IO.println("Embeddings : " + vectors.size() + " titres charges en "
				+ (System.nanoTime() - start) / 1_000_000 + " ms");
	}

	public void put(long titleId, float[] vector) {
		vectors.put(titleId, Arrays.copyOf(vector, vector.length));
	}

	public Optional<float[]> vectorOf(long titleId) {
		return Optional.ofNullable(vectors.get(titleId));
	}

	public int size() {
		return vectors.size();
	}

	// Les max titres les plus proches du vecteur, du plus proche au moins proche.
	public List<Match> nearest(float[] query, int max) {
		Objects.requireNonNull(query);
		if (max < 1) {
			throw new IllegalArgumentException("max doit etre >= 1");
		}
		// Tas des max meilleurs : le moins bon en tête, remplacé dès qu'on trouve mieux.
		var best = new PriorityQueue<Match>(max + 1, Comparator.comparingDouble(Match::score));
		vectors.forEach((titleId, vector) -> {
			best.add(new Match(titleId, Vectors.dot(query, vector)));
			if (best.size() > max) {
				best.poll();
			}
		});
		return best.stream().sorted(Comparator.comparingDouble(Match::score).reversed()).toList();
	}
}
