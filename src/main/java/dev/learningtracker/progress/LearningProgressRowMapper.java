package dev.learningtracker.progress;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;

import org.springframework.jdbc.core.RowMapper;

public class LearningProgressRowMapper implements RowMapper<LearningProgress> {

	@Override
	public LearningProgress mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
		OffsetDateTime lastStudiedAt = resultSet.getObject("progress_last_studied_at", OffsetDateTime.class);
		return new LearningProgress(
				resultSet.getString("progress_article_id"),
				LearningStatus.valueOf(resultSet.getString("progress_status")),
				resultSet.getString("progress_notes"),
				resultSet.getString("progress_questions"),
				ExerciseStatus.valueOf(resultSet.getString("progress_exercise_status")),
				lastStudiedAt == null ? null : lastStudiedAt.toInstant(),
				resultSet.getObject("progress_updated_at", OffsetDateTime.class).toInstant());
	}
}
