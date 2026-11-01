package fr.uge.cinelog.title;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Transactional(readOnly = true): transaction en lecture seule pour éviter le dirty checking
@Service
@Transactional(readOnly = true)
public class TitleService {
	private final TitleRepository titleRepository;

	public TitleService(TitleRepository titleRepository) {
		this.titleRepository = titleRepository;
	}

	public Optional<TitleDto> findById(long id) {
		return titleRepository.findById(id).map(TitleDto::from);
	}

	public List<TitleDto> findByTitle(String title) {
		return titleRepository.findByTitleIgnoreCase(title).stream().map(TitleDto::from).toList();
	}

	public List<TitleSummaryDto> search(String text, int max) {
		return titleRepository.findByTitleContainingIgnoreCaseOrderByImdbVotesDesc(text.strip(), Limit.of(max))
				.stream().map(TitleSummaryDto::from).toList();
	}

	public List<TitleDto> findByPerson(long personId) {
		return titleRepository.findDistinctByCredits_Person_Id(personId).stream().map(TitleDto::from).toList();
	}
}
