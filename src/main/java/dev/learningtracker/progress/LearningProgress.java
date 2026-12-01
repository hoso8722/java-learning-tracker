package dev.learningtracker.progress;

import java.time.Instant;

public record LearningProgress(
		String articleId,
		LearningStatus status,
		String notes,
		String questions,
		ExerciseStatus exerciseStatus,
		Instant lastStudiedAt,
		Instant updatedAt) {
}
