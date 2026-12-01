package dev.learningtracker.article;

import java.time.Instant;

public record ArticleResponse(
		String id,
		String title,
		String seriesId,
		String url,
		int sortOrder,
		Instant createdAt,
		Instant updatedAt) {

	public static ArticleResponse from(Article article) {
		return new ArticleResponse(
				article.id(),
				article.title(),
				article.seriesId(),
				article.url(),
				article.sortOrder(),
				article.createdAt(),
				article.updatedAt());
	}
}
