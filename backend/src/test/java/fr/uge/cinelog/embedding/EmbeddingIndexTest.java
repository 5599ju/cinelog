package fr.uge.cinelog.embedding;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// L'index seul, sans base ni modèle : des vecteurs de 128 composantes dont seules les deux premières varient.
class EmbeddingIndexTest {
	private static final int DIMENSIONS = 128;

	private EmbeddingIndex index;

	private static float[] vector(float x, float y) {
		var vector = new float[DIMENSIONS];
		vector[0] = x;
		vector[1] = y;
		return Vectors.truncate(vector, DIMENSIONS);
	}

	private static List<Long> ids(List<EmbeddingIndex.Match> matches) {
		return matches.stream().map(EmbeddingIndex.Match::titleId).toList();
	}

	@BeforeEach
	void fill() {
		index = new EmbeddingIndex(new EmbeddingProperties(Path.of("model.gguf"), 1, DIMENSIONS));
		index.put(1, vector(1, 0));
		index.put(2, vector(1, 1));
		index.put(3, vector(0, 1));
		index.put(4, vector(-1, 0));
	}

	@Test
	void shouldSortNearestByScore() {
		assertEquals(List.of(1L, 2L, 3L), ids(index.nearest(vector(1, 0), 3)));
	}

	@Test
	void shouldReturnAtMostWhatExists() {
		assertEquals(4, index.nearest(vector(1, 0), 10).size());
	}

	@Test
	void shouldCopyTheVectorGivenToPut() {
		var vector = vector(0, -1);
		index.put(5, vector);
		vector[1] = 1;
		assertEquals(5L, index.nearest(vector(0, -1), 1).getFirst().titleId());
	}

	@Test
	void shouldReplaceTheVectorOfTheSameTitle() {
		index.put(4, vector(1, 0));
		assertEquals(4, index.size());
		assertEquals(1, index.nearest(vector(1, 0), 2).get(1).score(), 1e-6);
	}

	@Test
	void shouldSimilarToExcludeTheTitleItself() {
		assertEquals(List.of(2L, 3L), ids(index.similarTo(1, 2, _ -> true)));
	}

	@Test
	void shouldSimilarToBeEmptyForATitleWithoutVector() {
		assertTrue(index.similarTo(42, 3, _ -> true).isEmpty());
	}

	@Test
	void shouldRejectAVectorOfTheWrongSize() {
		assertThrows(IllegalArgumentException.class, () -> index.put(5, new float[] { 1, 0 }));
		assertThrows(IllegalArgumentException.class, () -> index.nearest(new float[] { 1, 0 }, 1));
	}

	@Test
	void shouldRejectInvalidArguments() {
		assertThrows(IllegalArgumentException.class, () -> index.nearest(vector(1, 0), 0));
		assertThrows(NullPointerException.class, () -> index.nearest(null, 1));
		assertThrows(NullPointerException.class, () -> index.put(5, null));
	}

	@Test
	void centroidIsTheNormalizedMean() {
		var centre = index.centroid(List.of(1L, 3L)).orElseThrow();   // (1,0) et (0,1) -> direction (1,1)

		assertEquals(1.0, Vectors.dot(centre, vector(1, 1)), 1e-6);
	}

	@Test
	void centroidIsEmptyWithoutVectors() {
		assertAll(
				() -> assertTrue(index.centroid(List.of(99L)).isEmpty()),
				() -> assertTrue(index.centroid(List.of(1L, 4L)).isEmpty()));   // (1,0) + (-1,0) = vecteur nul
	}

	@Test
	void bestWithDistanceGivesTheFarthestFirst() {
		var farthest = index.best(vector(1, 0), 3, _ -> true, (_, similarity) -> 1 - similarity);

		assertEquals(List.of(4L, 3L, 2L), ids(farthest));
	}

	@Test
	void bestUsesTheTitleBonus() {
		// 3 est plus loin de (1,0) que 2, mais le bonus de 2 le fait passer devant
		var ranked = index.best(vector(1, 0), 2, id -> id != 4, (id, similarity) -> 1 - similarity + (id == 2 ? 1 : 0));

		assertEquals(List.of(2L, 3L), ids(ranked));
	}
}
