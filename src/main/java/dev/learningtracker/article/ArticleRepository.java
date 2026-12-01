package dev.learningtracker.article;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class ArticleRepository {

	private static final RowMapper<Article> ARTICLE_ROW_MAPPER = ArticleRepository::mapArticle;

	private final JdbcTemplate jdbcTemplate;

	public ArticleRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public Article insert(NewArticle article) {
		return jdbcTemplate.queryForObject("""
				INSERT INTO articles (id, title, series_id, url, sort_order)
				VALUES (?, ?, ?, ?, ?)
				RETURNING id, title, series_id, url, sort_order, created_at, updated_at
				""",
				ARTICLE_ROW_MAPPER,
				article.id(),
				article.title(),
				article.seriesId(),
				article.url(),
				article.sortOrder());
	}

	private static Article mapArticle(ResultSet resultSet, int rowNumber) throws SQLException {
		return new Article(
				resultSet.getString("id"),
				resultSet.getString("title"),
				resultSet.getString("series_id"),
				resultSet.getString("url"),
				resultSet.getInt("sort_order"),
				resultSet.getObject("created_at", OffsetDateTime.class).toInstant(),
				resultSet.getObject("updated_at", OffsetDateTime.class).toInstant());
	}
}
