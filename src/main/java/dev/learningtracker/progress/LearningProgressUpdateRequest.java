package dev.learningtracker.progress;

import jakarta.validation.constraints.NotNull;

public record LearningProgressUpdateRequest(
		@NotNull LearningStatus status,
		String notes,
		String questions,
		@NotNull ExerciseStatus exerciseStatus) {
}
