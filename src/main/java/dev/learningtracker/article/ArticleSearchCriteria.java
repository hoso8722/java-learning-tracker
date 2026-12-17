package dev.learningtracker.article;

import dev.learningtracker.progress.LearningStatus;

public record ArticleSearchCriteria(String query, String seriesId, LearningStatus status) {

	public static ArticleSearchCriteria of(String query, String seriesId, LearningStatus status) {
		return new ArticleSearchCriteria(normalize(query), normalize(seriesId), status);
	}

	private static String normalize(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.strip();
	}
}
