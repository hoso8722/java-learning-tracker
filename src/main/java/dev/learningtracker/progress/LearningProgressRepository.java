package dev.learningtracker.progress;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class LearningProgressRepository {

	private static final LearningProgressRowMapper ROW_MAPPER = new LearningProgressRowMapper();
	private static final String PROGRESS_COLUMNS = """
			article_id AS progress_article_id,
			status AS progress_status,
			notes AS progress_notes,
			questions AS progress_questions,
			exercise_status AS progress_exercise_status,
			last_studied_at AS progress_last_studied_at,
			updated_at AS progress_updated_at
			""";

	private final JdbcTemplate jdbcTemplate;

	public LearningProgressRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public void createInitialProgress(String articleId) {
		jdbcTemplate.update(
				"INSERT INTO learning_progress (article_id) VALUES (?)",
				articleId);
	}

	public Optional<LearningProgress> findByArticleId(String articleId) {
		List<LearningProgress> progress = jdbcTemplate.query(
				"SELECT " + PROGRESS_COLUMNS + "FROM learning_progress WHERE article_id = ?",
				ROW_MAPPER,
				articleId);
		return progress.stream().findFirst();
	}

	public Optional<LearningProgress> update(
			String articleId,
			LearningStatus status,
			String notes,
			String questions,
			ExerciseStatus exerciseStatus) {
		List<LearningProgress> progress = jdbcTemplate.query("""
				UPDATE learning_progress
				SET status = ?,
				    notes = ?,
				    questions = ?,
				    exercise_status = ?,
				    last_studied_at = CURRENT_TIMESTAMP,
				    updated_at = CURRENT_TIMESTAMP
				WHERE article_id = ?
				RETURNING
				""" + PROGRESS_COLUMNS,
				ROW_MAPPER,
				status.name(),
				notes,
				questions,
				exerciseStatus.name(),
				articleId);
		return progress.stream().findFirst();
	}
}
