package fr.uge.cinelog.embedding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// L'index sans base : load() n'est pas appelé, le dépôt n'est donc pas utilisé.
class EmbeddingIndexTest {
	private EmbeddingIndex index;

	@BeforeEach
	void fill() {
		index = new EmbeddingIndex(null);
		index.put(1, Vectors.truncate(new float[] { 1, 0 }, 2));
		index.put(2, Vectors.truncate(new float[] { 1, 1 }, 2));
		index.put(3, Vectors.truncate(new float[] { 0, 1 }, 2));
		index.put(4, Vectors.truncate(new float[] { -1, 0 }, 2));
	}

	@Test
	void nearestAreSortedByScore() {
		var ids = index.nearest(new float[] { 1, 0 }, 3).stream().map(EmbeddingIndex.Match::titleId).toList();
		assertEquals(List.of(1L, 2L, 3L), ids);
	}

	@Test
	void nearestReturnsAtMostWhatExists() {
		assertEquals(4, index.nearest(new float[] { 1, 0 }, 10).size());
	}

	@Test
	void putCopiesTheVector() {
		var vector = Vectors.truncate(new float[] { 0, -1 }, 2);
		index.put(5, vector);
		vector[1] = 1; // modifier le tableau après coup ne doit pas changer l'index
		assertEquals(5L, index.nearest(new float[] { 0, -1 }, 1).getFirst().titleId());
	}

	@Test
	void putReplacesTheVector() {
		index.put(4, Vectors.truncate(new float[] { 1, 0 }, 2));
		assertEquals(4, index.size());
		assertEquals(1, index.nearest(new float[] { 1, 0 }, 2).get(1).score(), 1e-6);
	}

	@Test
	void invalidArgumentsAreRejected() {
		assertThrows(IllegalArgumentException.class, () -> index.nearest(new float[] { 1, 0 }, 0));
		assertThrows(NullPointerException.class, () -> index.nearest(null, 1));
		assertThrows(NullPointerException.class, () -> index.put(5, null));
	}
}
