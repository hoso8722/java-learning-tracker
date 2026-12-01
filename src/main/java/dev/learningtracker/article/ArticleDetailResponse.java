package dev.learningtracker.article;

import dev.learningtracker.progress.LearningProgressResponse;

public record ArticleDetailResponse(
		ArticleResponse article,
		LearningProgressResponse progress) {

	public static ArticleDetailResponse from(ArticleCatalogEntry entry) {
		return new ArticleDetailResponse(
				ArticleResponse.from(entry.article()),
				LearningProgressResponse.from(entry.progress()));
	}
}
