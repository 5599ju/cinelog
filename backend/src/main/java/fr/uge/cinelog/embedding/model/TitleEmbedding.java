package fr.uge.cinelog.embedding.model;

import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import fr.uge.cinelog.embedding.Vectors;

// Vecteur d'un titre, calculé une fois à partir de son titre, ses genres et son synopsis.
// Seul l'identifiant du titre est gardé (pas de relation @OneToOne) : le vecteur sert
// uniquement à l'index en mémoire, qui n'a pas besoin de charger le titre.
@Entity
@Table(name = "title_embedding")
public class TitleEmbedding {
	@Id
	private Long titleId;
	// float32 little-endian, voir Vectors.toBytes
	@Column(nullable = false)
	private byte[] embedding;

	TitleEmbedding() {}

	public TitleEmbedding(long titleId, float[] vector) {
		this.titleId = titleId;
		this.embedding = Vectors.toBytes(Objects.requireNonNull(vector));
	}

	public long getTitleId() { return titleId; }
	public float[] getVector() { return Vectors.fromBytes(embedding); }
}
