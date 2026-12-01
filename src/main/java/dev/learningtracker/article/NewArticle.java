package dev.learningtracker.article;

public record NewArticle(
		String id,
		String title,
		String seriesId,
		String url,
		int sortOrder) {
}
