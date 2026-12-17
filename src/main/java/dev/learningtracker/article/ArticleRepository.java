package dev.learningtracker.article;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import dev.learningtracker.progress.LearningProgressRowMapper;

@Repository
public class ArticleRepository {

	private static final RowMapper<Article> ARTICLE_ROW_MAPPER = ArticleRepository::mapArticle;
	private static final LearningProgressRowMapper LEARNING_PROGRESS_ROW_MAPPER = new LearningProgressRowMapper();
	private static final RowMapper<ArticleCatalogEntry> CATALOG_ENTRY_ROW_MAPPER = (resultSet, rowNumber) ->
			new ArticleCatalogEntry(
					mapArticle(resultSet, rowNumber),
					LEARNING_PROGRESS_ROW_MAPPER.mapRow(resultSet, rowNumber));
	private static final String CATALOG_SELECT = """
			SELECT a.id, a.title, a.series_id, a.url, a.sort_order, a.created_at, a.updated_at,
			       p.article_id AS progress_article_id,
			       p.status AS progress_status,
			       p.notes AS progress_notes,
			       p.questions AS progress_questions,
			       p.exercise_status AS progress_exercise_status,
			       p.last_studied_at AS progress_last_studied_at,
			       p.updated_at AS progress_updated_at
			FROM articles a
			JOIN learning_progress p ON p.article_id = a.id
			""";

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

	public Optional<ArticleCatalogEntry> findCatalogEntryById(String articleId) {
		List<ArticleCatalogEntry> entries = jdbcTemplate.query(
				CATALOG_SELECT + "WHERE a.id = ?",
				CATALOG_ENTRY_ROW_MAPPER,
				articleId);
		return entries.stream().findFirst();
	}

	public List<ArticleCatalogEntry> findCatalogPage(
			ArticleSearchCriteria criteria,
			int size,
			long offset) {
		SqlCondition condition = buildCondition(criteria);
		List<Object> parameters = new ArrayList<>(condition.parameters());
		parameters.add(size);
		parameters.add(offset);
		return jdbcTemplate.query(
				CATALOG_SELECT + condition.where() + """
						ORDER BY a.series_id, a.sort_order, a.id
						LIMIT ? OFFSET ?
						""",
				CATALOG_ENTRY_ROW_MAPPER,
				parameters.toArray());
	}

	public long count(ArticleSearchCriteria criteria) {
		SqlCondition condition = buildCondition(criteria);
		return jdbcTemplate.queryForObject(
				"""
				SELECT COUNT(*)
				FROM articles a
				JOIN learning_progress p ON p.article_id = a.id
				""" + condition.where(),
				Long.class,
				condition.parameters().toArray());
	}

	private static SqlCondition buildCondition(ArticleSearchCriteria criteria) {
		List<String> conditions = new ArrayList<>();
		List<Object> parameters = new ArrayList<>();
		if (criteria.query() != null) {
			String pattern = "%" + escapeLike(criteria.query()) + "%";
			conditions.add("(a.id ILIKE ? ESCAPE '\\' OR a.title ILIKE ? ESCAPE '\\')");
			parameters.add(pattern);
			parameters.add(pattern);
		}
		if (criteria.seriesId() != null) {
			conditions.add("a.series_id = ?");
			parameters.add(criteria.seriesId());
		}
		if (criteria.status() != null) {
			conditions.add("p.status = ?");
			parameters.add(criteria.status().name());
		}
		String where = conditions.isEmpty() ? "" : "WHERE " + String.join(" AND ", conditions) + "\n";
		return new SqlCondition(where, parameters);
	}

	private static String escapeLike(String value) {
		return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}

	private record SqlCondition(String where, List<Object> parameters) {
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
