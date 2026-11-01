package fr.uge.cinelog.embedding;

import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import fr.uge.cinelog.embedding.model.TitleEmbedding;

public interface TitleEmbeddingRepository extends JpaRepository<TitleEmbedding, Long> {
	String WITHOUT_EMBEDDING = """
			from Title t where t.synopsis is not null
			and not exists (select 1 from TitleEmbedding e where e.titleId = t.id)""";

	// Titres qui ont un synopsis mais pas encore de vecteur, les plus connus d'abord.
	@Query("select t.id " + WITHOUT_EMBEDDING + " order by t.imdbVotes desc")
	List<Long> findTitleIdsWithoutEmbedding(Limit limit);

	@Query("select count(t) " + WITHOUT_EMBEDDING)
	long countTitlesWithoutEmbedding();

	// Lecture par paquets dans l'ordre des identifiants, pour charger l'index sans tout
	// garder en mémoire deux fois.
	List<TitleEmbedding> findByTitleIdGreaterThanOrderByTitleId(long titleId, Limit limit);
}
