package dev.learningtracker;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class JavaLearningTrackerApplicationTests {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private final HttpClient httpClient = HttpClient.newHttpClient();

	@LocalServerPort
	private int port;

	private String articleId;

	@BeforeEach
	void setUpArticleId() {
		articleId = "test-article-" + UUID.randomUUID();
	}

	@AfterEach
	void deleteTestArticle() {
		jdbcTemplate.update("DELETE FROM learning_progress WHERE article_id = ?", articleId);
		jdbcTemplate.update("DELETE FROM articles WHERE id = ?", articleId);
	}

	@Test
	void healthEndpointReturnsUp() throws Exception {
		var request = HttpRequest.newBuilder().uri(URI.create("http://127.0.0.1:" + port + "/actuator/health"))
				.GET().build();
		var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

		assertEquals(200, response.statusCode());
		assertTrue(response.body().contains("\"status\":\"UP\""));
	}

	@Test
	void flywayCreatesInitialTables() {
		var tableCount = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM information_schema.tables "
						+ "WHERE table_schema = current_schema() "
						+ "AND table_name IN ('articles', 'learning_progress')",
				Integer.class);
		var migrationCount = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM flyway_schema_history WHERE version = '1' AND success = true",
				Integer.class);

		assertEquals(2, tableCount);
		assertEquals(1, migrationCount);
	}

	@Test
	void registeringArticleCreatesArticleAndInitialProgress() throws Exception {
		var response = postArticle(articleRequest("Java Basics", "java-basics", 1));

		assertEquals(201, response.statusCode());
		assertTrue(response.body().contains("\"id\":\"" + articleId + "\""));
		assertTrue(response.body().contains("\"title\":\"Java Basics\""));
		assertTrue(response.body().contains("\"createdAt\":"));
		assertEquals("/api/v1/articles/" + articleId,
				URI.create(response.headers().firstValue("Location").orElseThrow()).getPath());
		assertEquals(1, jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM articles WHERE id = ?", Integer.class, articleId));
		assertEquals("NOT_STARTED", jdbcTemplate.queryForObject(
				"SELECT status FROM learning_progress WHERE article_id = ?", String.class, articleId));
	}

	@Test
	void duplicateArticleIdReturnsConflict() throws Exception {
		var firstResponse = postArticle(articleRequest("Java Basics", "java-basics", 1));
		var duplicateResponse = postArticle(articleRequest("Java Basics", "java-basics", 1));

		assertEquals(201, firstResponse.statusCode());
		assertEquals(409, duplicateResponse.statusCode());
		assertTrue(duplicateResponse.body().contains("\"status\":409"));
		assertEquals(1, jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM articles WHERE id = ?", Integer.class, articleId));
	}

	@Test
	void invalidArticleRequestReturnsBadRequestWithoutSaving() throws Exception {
		var response = postArticle(articleRequest(" ", "", -1));

		assertEquals(400, response.statusCode());
		assertTrue(response.body().contains("\"status\":400"));
		assertTrue(response.body().contains("\"errors\""));
		assertEquals(0, jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM articles WHERE id = ?", Integer.class, articleId));
	}

	private HttpResponse<String> postArticle(String requestBody) throws Exception {
		var request = HttpRequest.newBuilder()
				.uri(URI.create("http://127.0.0.1:" + port + "/api/v1/articles"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(requestBody))
				.build();
		return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
	}

	private String articleRequest(String title, String seriesId, int sortOrder) {
		return """
				{
				  "id": "%s",
				  "title": "%s",
				  "seriesId": "%s",
				  "url": null,
				  "sortOrder": %d
				}
				""".formatted(articleId, title, seriesId, sortOrder);
	}
}
