package fr.uge.cinelog.embedding;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.ToDoubleBiFunction;

import org.springframework.stereotype.Component;

// Tous les vecteurs des titres en mémoire, pour comparer une recherche à tout le catalogue sans relire la base
@Component
public final class EmbeddingIndex {

	public record Match(long titleId, double score) {}

	private final int dimensions;
	private final Map<Long, float[]> vectors;

	public EmbeddingIndex(EmbeddingProperties properties) {
		this.dimensions = properties.dimensions();
		this.vectors = new ConcurrentHashMap<>();
	}

	public void put(long titleId, float[] vector) {
		checkDimensions(vector);
		vectors.put(titleId, Arrays.copyOf(vector, vector.length));
	}

	public int size() {
		return vectors.size();
	}

	// Les max titres les plus proches du vecteur, du plus proche au moins proche
	public List<Match> nearest(float[] query, int max) {
		return nearest(query, max, _ -> true);
	}

	// Pareil, mais seulement parmi les titres acceptes par keep (filtres genre, annee, pays...).
	public List<Match> nearest(float[] query, int max, Predicate<Long> keep) {
		return best(query, max, keep, (_, similarity) -> similarity);
	}

	// Les max titres acceptes par keep qui ont le plus grand score, du meilleur au moins bon.
	// score(titleId, similarite avec query) : nearest garde la similarite, DISCOVER prend l'eloignement
	// (1 - similarite) plus un bonus de popularite
	public List<Match> best(float[] query, int max, Predicate<Long> keep, ToDoubleBiFunction<Long, Double> scoring) {
		checkDimensions(query);
		Objects.requireNonNull(keep);
		Objects.requireNonNull(scoring);
		if (max < 1) {
			throw new IllegalArgumentException("max doit être >= 1 : " + max);
		}
		// Tas des max meilleurs, le min est à la racine : un titre n'y entre que s'il fait mieux
		var best = new PriorityQueue<Match>(max, Comparator.comparingDouble(Match::score));
		vectors.forEach((titleId, vector) -> {
			if (keep.test(titleId)) {   // titre refuse par le filtre : on passe au suivant
				offer(best, max, new Match(titleId, scoring.applyAsDouble(titleId, Vectors.dot(query, vector))));
			}
		});
		return best.stream().sorted(Comparator.comparingDouble(Match::score).reversed()).toList();
	}

	// Ajoute match dans le tas des max meilleurs s'il y a de la place ou s'il est >= racine (min)
	private static void offer(PriorityQueue<Match> best, int max, Match match) {
		if (best.size() < max) {
			best.add(match);
		} else if (match.score() > best.peek().score()) {
			best.poll();
			best.add(match);
		}
	}

	// Les max titres les plus proches d'un titre de l'index acceptes par keep, sans lui-même
	// (vide s'il n'a pas de vecteur)
	public List<Match> similarTo(long titleId, int max, Predicate<Long> keep) {
		var vector = vectors.get(titleId);
		if (vector == null) {
			return List.of();
		}
		return nearest(vector, max, id -> id != titleId && keep.test(id));
	}

	// Centre (moyenne remise a la norme 1) des vecteurs de ces titres : le "gout moyen" d'une watchlist.
	// Vide si aucun de ces titres n'a de vecteur.
	public Optional<float[]> centroid(Collection<Long> titleIds) {
		Objects.requireNonNull(titleIds);
		var found = titleIds.stream().map(vectors::get).filter(Objects::nonNull).toList();
		if (found.isEmpty()) {
			return Optional.empty();
		}
		var sum = new float[dimensions];
		found.forEach(vector -> addTo(sum, vector));
		try {
			return Optional.of(Vectors.truncate(sum, dimensions));   // remet la norme a 1
		} catch (IllegalArgumentException _) {
			return Optional.empty();   // vecteurs qui s'annulent (somme nulle) : pas de centre
		}
	}

	private static void addTo(float[] sum, float[] vector) {
		for (var i = 0; i < sum.length; i++) {
			sum[i] += vector[i];
		}
	}

	private void checkDimensions(float[] vector) {
		Objects.requireNonNull(vector);
		if (vector.length != dimensions) {
			throw new IllegalArgumentException("vecteur de taille " + vector.length + " au lieu de " + dimensions);
		}
	}
}
