package dev.learningtracker.progress;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class LearningProgressRepository {

	private final JdbcTemplate jdbcTemplate;

	public LearningProgressRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public void createInitialProgress(String articleId) {
		jdbcTemplate.update(
				"INSERT INTO learning_progress (article_id) VALUES (?)",
				articleId);
	}
}
