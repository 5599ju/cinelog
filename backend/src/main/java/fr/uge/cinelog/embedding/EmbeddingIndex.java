package fr.uge.cinelog.embedding;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

// Tous les vecteurs des titres en mémoire, pour comparer une recherche à tout le catalogue sans relire la base.
// Recherche exhaustive : un produit scalaire par titre, quelques dizaines de millisecondes pour 190 000 titres.
// Thread-safe : la tâche de fond ajoute des vecteurs pendant que des recherches lisent l'index.
// Chaque tableau est copié à l'entrée et n'est plus jamais modifié ensuite.
@Component
public final class EmbeddingIndex {
	// Titre trouvé et sa similarité avec la recherche
	public record Match(long titleId, double score) {}

	private final int dimensions;
	private final Map<Long, float[]> vectors;

	public EmbeddingIndex(EmbeddingProperties properties) {
		this.dimensions = properties.dimensions();
		this.vectors = new ConcurrentHashMap<>();
	}

	public void put(long titleId, float[] vector) {
		checkDimensions(vector);
		vectors.put(titleId, vector.clone());
	}

	public int size() {
		return vectors.size();
	}

	// Les max titres les plus proches du vecteur, du plus proche au moins proche
	public List<Match> nearest(float[] query, int max) {
		checkDimensions(query);
		if (max < 1) {
			throw new IllegalArgumentException("max doit être >= 1 : " + max);
		}
		// Tas des max meilleurs, le moins bon en tête : un titre n'y entre que s'il fait mieux
		var best = new PriorityQueue<Match>(max, Comparator.comparingDouble(Match::score));
		vectors.forEach((titleId, vector) -> {
			var score = Vectors.dot(query, vector);
			if (best.size() < max) {
				best.add(new Match(titleId, score));
			} else if (score > best.peek().score()) {
				best.poll();
				best.add(new Match(titleId, score));
			}
		});
		return best.stream().sorted(Comparator.comparingDouble(Match::score).reversed()).toList();
	}

	// Les max titres les plus proches d'un titre de l'index, sans lui-même (vide s'il n'a pas de vecteur)
	public List<Match> similarTo(long titleId, int max) {
		var vector = vectors.get(titleId);
		if (vector == null) {
			return List.of();
		}
		return nearest(vector, max + 1).stream()
				.filter(match -> match.titleId() != titleId)
				.limit(max)
				.toList();
	}

	private void checkDimensions(float[] vector) {
		Objects.requireNonNull(vector);
		if (vector.length != dimensions) {
			throw new IllegalArgumentException("vecteur de taille " + vector.length + " au lieu de " + dimensions);
		}
	}
}
