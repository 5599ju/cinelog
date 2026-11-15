package fr.uge.cinelog.embedding.model;

import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import fr.uge.cinelog.embedding.Vectors;

@Entity
@Table(name = "title_embedding")
public class TitleEmbedding {
	@Id
	private Long titleId;
	@Column(nullable = false)
	private byte[] embedding;

	TitleEmbedding() {}

	public TitleEmbedding(long titleId, float[] vector) {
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
