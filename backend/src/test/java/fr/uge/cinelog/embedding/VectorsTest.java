package fr.uge.cinelog.embedding;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class VectorsTest {
	private static final double EPSILON = 1e-6;

	@Test
	void truncateKeepsFirstComponentsWithUnitNorm() {
		var v = Vectors.truncate(new float[] { 3, 4, 100 }, 2);
		assertArrayEquals(new float[] { 0.6f, 0.8f }, v, 1e-6f);
		assertEquals(1, Vectors.dot(v, v), EPSILON);
	}

	@Test
	void truncateRejectsInvalidSizes() {
		assertThrows(IllegalArgumentException.class, () -> Vectors.truncate(new float[] { 1, 0 }, 0));
		assertThrows(IllegalArgumentException.class, () -> Vectors.truncate(new float[] { 1, 0 }, 3));
		assertThrows(IllegalArgumentException.class, () -> Vectors.truncate(new float[] { 0, 0 }, 2));
	}

	@Test
	void dotOfUnitVectorsIsTheCosine() {
		assertEquals(1, Vectors.dot(new float[] { 1, 0 }, new float[] { 1, 0 }), EPSILON);
		assertEquals(0, Vectors.dot(new float[] { 1, 0 }, new float[] { 0, 1 }), EPSILON);
		assertEquals(-1, Vectors.dot(new float[] { 1, 0 }, new float[] { -1, 0 }), EPSILON);
	}

	@Test
	void dotRejectsDifferentSizes() {
		assertThrows(IllegalArgumentException.class, () -> Vectors.dot(new float[2], new float[3]));
	}

	@Test
	void bytesRoundTrip() {
		var v = new float[] { 0.25f, -1.5f, 3.0e-7f };
		var bytes = Vectors.toBytes(v);
		assertEquals(12, bytes.length);
		assertArrayEquals(v, Vectors.fromBytes(bytes));
	}

	@Test
	void fromBytesRejectsTruncatedData() {
		assertThrows(IllegalArgumentException.class, () -> Vectors.fromBytes(new byte[5]));
	}
}
