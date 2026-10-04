package fr.uge.cinelog.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.uge.cinelog.persistence.repository.TitleRepository;
import fr.uge.cinelog.web.TitleDto;

@Service
@Transactional(readOnly = true)
public class CatalogService {
	private final TitleRepository titleRepository;

	public CatalogService(TitleRepository titleRepository) {
		this.titleRepository = titleRepository;
	}

	public Optional<TitleDto> findById(long id) {
		return titleRepository.findById(id).map(TitleDto::from);
	}

	public List<TitleDto> findByTitle(String title) {
		return titleRepository.findByTitleIgnoreCase(title).stream().map(TitleDto::from).toList();
	}
}
