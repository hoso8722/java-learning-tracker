package dev.learningtracker.article;

import java.util.List;

public record ArticlePageResponse(
		List<ArticleDetailResponse> items,
		int page,
		int size,
		long totalElements,
		long totalPages) {
}
