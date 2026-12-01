package dev.learningtracker.progress;

import java.time.Instant;

public record LearningProgressResponse(
		String articleId,
		LearningStatus status,
		String notes,
		String questions,
		ExerciseStatus exerciseStatus,
		Instant lastStudiedAt,
		Instant updatedAt) {

	public static LearningProgressResponse from(LearningProgress progress) {
		return new LearningProgressResponse(
				progress.articleId(),
				progress.status(),
				progress.notes(),
				progress.questions(),
				progress.exerciseStatus(),
				progress.lastStudiedAt(),
				progress.updatedAt());
	}
}
