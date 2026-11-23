package fr.uge.cinelog.embedding.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EmbeddingTest {

    @Test
    void keepsTheTitleIdAndTheVector() {
        var embedding = new Embedding(42, new float[] { 0.6f, -0.8f });

        assertAll(
                () -> assertEquals(42, embedding.getTitleId()),
                () -> assertArrayEquals(new float[] { 0.6f, -0.8f }, embedding.getVector()));
    }

    @Test
    void vectorIsCopied() {
        var vector = new float[] { 1, 0 };
        var embedding = new Embedding(1, vector);
        vector[0] = 5;

        assertEquals(1, embedding.getVector()[0]);
    }

    @Test
    void nullVectorThrows() {
        assertThrows(NullPointerException.class, () -> new Embedding(1, null));
    }
}
