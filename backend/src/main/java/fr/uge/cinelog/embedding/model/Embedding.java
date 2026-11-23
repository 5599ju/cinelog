package fr.uge.cinelog.embedding.model;

import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import fr.uge.cinelog.embedding.Vectors;

@Entity
@Table(name = "title_embedding")
public class Embedding {
	@Id
	private Long titleId;
	// Meme taille que dans import.sql : 768 composantes float32 au plus = 3072 octets
	@Column(nullable = false, length = 3072)
	private byte[] embedding;

	Embedding() {}

	public Embedding(long titleId, float[] vector) {
		this.titleId = titleId;
		this.embedding = Vectors.toBytes(Objects.requireNonNull(vector));
	}

	public long getTitleId() {
		return titleId;
	}

	public float[] getVector() {
		return Vectors.fromBytes(embedding);
	}
}
