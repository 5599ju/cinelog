package fr.uge.cinelog.title;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

// Noms de tous les titres en mémoire, les plus votés d'abord.
// Un "like '%dune%'" ne peut pas utiliser d'index : H2 lisait toute la table title (synopsis compris)
@Component
final class TitleNameIndex {
	private record Name(long id, String lowerTitle) {}

	private final List<Name> names;
	// Votes IMDb de chaque titre
	private final Map<Long, Long> votes;

	TitleNameIndex(TitleRepository titleRepository) {
		Objects.requireNonNull(titleRepository);
		var all = titleRepository.findAllNames();
		// Trié une fois ici : un filtre garde l'ordre, les résultats sont donc déjà les plus votés d'abord.
		this.names = all.stream()
				.sorted(Comparator.comparing(TitleName::imdbVotes, Comparator.nullsLast(Comparator.reverseOrder())))
				.map(name -> new Name(name.id(), lower(name.title())))
				.toList();
		this.votes = all.stream()
				.filter(name -> name.imdbVotes() != null)
				.collect(Collectors.toUnmodifiableMap(TitleName::id, TitleName::imdbVotes));
	}

	// Votes IMDb du titre, 0 s'ils sont inconnus
	long votes(long titleId) {
		return votes.getOrDefault(titleId, 0L);
	}

	// Ids des titres qui s'appellent exactement text (sans tenir compte de la casse), max au plus.
	List<Long> exact(String text, int max) {
		var wanted = lower(text);
		return find(name -> name.lowerTitle().equals(wanted), max);
	}

	// Ids des titres dont le nom contient text (sans tenir compte de la casse), max au plus.
	List<Long> containing(String text, int max) {
		var wanted = lower(text);
		return find(name -> name.lowerTitle().contains(wanted), max);
	}

	private List<Long> find(Predicate<Name> filter, int max) {
		return names.stream().filter(filter).limit(max).map(Name::id).toList();
	}

	private static String lower(String text) {
		return text.strip().toLowerCase(Locale.ROOT);
	}
}
