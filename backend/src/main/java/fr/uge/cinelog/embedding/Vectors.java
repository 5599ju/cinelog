package fr.uge.cinelog.embedding;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;

// Opérations sur les vecteurs d'embedding. Tous les vecteurs manipulés sont de norme 1
// la similarité cosinus se réduit alors au produit scalaire.
public final class Vectors {
	private Vectors() {
		throw new AssertionError("Classe utilitaire : pas d'instance");
	}

	// Garde les premières composantes puis remet la norme à 1 (troncature "Matryoshka")
	public static float[] truncate(float[] vector, int dimensions) {
		Objects.requireNonNull(vector);
		if (dimensions < 1 || dimensions > vector.length) {
			throw new IllegalArgumentException("dimensions entre 1 et " + vector.length + " : " + dimensions);
		}
		var norm = 0.0;
		for (var i = 0; i < dimensions; i++) {
			norm += vector[i] * vector[i];
		}
		norm = Math.sqrt(norm);
		if (norm == 0) {
			throw new IllegalArgumentException("vecteur nul");
		}
		var result = new float[dimensions];
		for (var i = 0; i < dimensions; i++) {
			result[i] = (float) (vector[i] / norm);
		}
		return result;
	}

	// Similarité cosinus de deux vecteurs de norme 1 : de -1 (opposés) à 1 (directions identiques)
	public static double dot(float[] a, float[] b) {
		if (a.length != b.length) {
			throw new IllegalArgumentException("tailles differentes : " + a.length + " et " + b.length);
		}
		var sum = 0.0;
		for (var i = 0; i < a.length; i++) {
			sum += a[i] * b[i];
		}
		return sum;
	}

	// Stockage en base : 4 octets par composante (float32, little-endian)
	public static byte[] toBytes(float[] vector) {
		var buffer = ByteBuffer.allocate(vector.length * Float.BYTES).order(ByteOrder.LITTLE_ENDIAN);
		buffer.asFloatBuffer().put(vector);
		return buffer.array();
	}

	public static float[] fromBytes(byte[] bytes) {
		if (bytes.length % Float.BYTES != 0) {
			throw new IllegalArgumentException("taille non multiple de 4 : " + bytes.length);
		}
		var vector = new float[bytes.length / Float.BYTES];
		ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(vector);
		return vector;
	}
}
