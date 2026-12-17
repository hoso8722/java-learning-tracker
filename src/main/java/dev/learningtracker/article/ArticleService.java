package dev.learningtracker.article;

import java.util.List;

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

	@Transactional(readOnly = true)
	public ArticleDetailResponse findDetailById(String articleId) {
		return articleRepository.findCatalogEntryById(articleId)
				.map(ArticleDetailResponse::from)
				.orElseThrow(() -> new ArticleNotFoundException(articleId));
	}

	@Transactional(readOnly = true)
	public ArticlePageResponse findPage(ArticleSearchCriteria criteria, int page, int size) {
		long totalElements = articleRepository.count(criteria);
		long offset = (long) page * size;
		List<ArticleDetailResponse> items = articleRepository.findCatalogPage(criteria, size, offset).stream()
				.map(ArticleDetailResponse::from)
				.toList();
		long totalPages = totalElements / size + (totalElements % size == 0 ? 0 : 1);
		return new ArticlePageResponse(items, page, size, totalElements, totalPages);
	}
}
