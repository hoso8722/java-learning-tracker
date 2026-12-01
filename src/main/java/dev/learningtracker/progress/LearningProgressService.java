package dev.learningtracker.progress;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.learningtracker.article.ArticleNotFoundException;

@Service
public class LearningProgressService {

	private final LearningProgressRepository learningProgressRepository;

	public LearningProgressService(LearningProgressRepository learningProgressRepository) {
		this.learningProgressRepository = learningProgressRepository;
	}

	@Transactional(readOnly = true)
	public LearningProgressResponse findByArticleId(String articleId) {
		return learningProgressRepository.findByArticleId(articleId)
				.map(LearningProgressResponse::from)
				.orElseThrow(() -> new ArticleNotFoundException(articleId));
	}

	@Transactional
	public LearningProgressResponse update(String articleId, LearningProgressUpdateRequest request) {
		return learningProgressRepository.update(
						articleId,
						request.status(),
						request.notes(),
						request.questions(),
						request.exerciseStatus())
				.map(LearningProgressResponse::from)
				.orElseThrow(() -> new ArticleNotFoundException(articleId));
	}
}
