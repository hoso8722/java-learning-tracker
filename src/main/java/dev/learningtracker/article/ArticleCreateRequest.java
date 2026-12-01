package dev.learningtracker.article;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

public record ArticleCreateRequest(
		@NotBlank
		@Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*", message = "must be a lowercase hyphen-separated identifier")
		String id,
		@NotBlank String title,
		@NotBlank
		@Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*", message = "must be a lowercase hyphen-separated identifier")
		String seriesId,
		String url,
		@NotNull @PositiveOrZero Integer sortOrder) {
}
