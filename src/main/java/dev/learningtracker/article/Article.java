package dev.learningtracker.article;

import java.time.Instant;

public record Article(
		String id,
		String title,
		String seriesId,
		String url,
		int sortOrder,
		Instant createdAt,
		Instant updatedAt) {
}
