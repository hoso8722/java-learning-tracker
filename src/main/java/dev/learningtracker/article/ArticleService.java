package dev.learningtracker.article;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.learningtracker.progress.LearningProgressRepository;

@Service
public class ArticleService {

	private final ArticleRepository articleRepository;
	private final LearningProgressRepository learningProgressRepository;

	public ArticleService(
			ArticleRepository articleRepository,
			LearningProgressRepository learningProgressRepository) {
		this.articleRepository = articleRepository;
		this.learningProgressRepository = learningProgressRepository;
	}

	@Transactional
	public Article register(ArticleCreateRequest request) {
		try {
			NewArticle newArticle = new NewArticle(
					request.id(),
					request.title(),
					request.seriesId(),
					request.url(),
					request.sortOrder());
			Article article = articleRepository.insert(newArticle);
			learningProgressRepository.createInitialProgress(article.id());
			return article;
		} catch (DuplicateKeyException exception) {
			throw new DuplicateArticleException(request.id(), exception);
		}
	}
}
