package dev.learningtracker;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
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
	private List<String> testArticleIds;

	@BeforeEach
	void setUpArticleId() {
		articleId = "test-article-" + UUID.randomUUID();
		testArticleIds = new ArrayList<>(List.of(articleId));
	}

	@AfterEach
	void deleteTestArticle() {
		testArticleIds.forEach(id -> jdbcTemplate.update(
				"DELETE FROM learning_progress WHERE article_id = ?", id));
		testArticleIds.forEach(id -> jdbcTemplate.update("DELETE FROM articles WHERE id = ?", id));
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
		var response = postArticle(articleRequest(articleId, "Java Basics", "java-basics", 1));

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
		var firstResponse = postArticle(articleRequest(articleId, "Java Basics", "java-basics", 1));
		var duplicateResponse = postArticle(articleRequest(articleId, "Java Basics", "java-basics", 1));

		assertEquals(201, firstResponse.statusCode());
		assertEquals(409, duplicateResponse.statusCode());
		assertTrue(duplicateResponse.body().contains("\"status\":409"));
		assertEquals(1, jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM articles WHERE id = ?", Integer.class, articleId));
	}

	@Test
	void invalidArticleRequestReturnsBadRequestWithoutSaving() throws Exception {
		var response = postArticle(articleRequest(articleId, " ", "", -1));

		assertEquals(400, response.statusCode());
		assertTrue(response.body().contains("\"status\":400"));
		assertTrue(response.body().contains("\"errors\""));
		assertEquals(0, jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM articles WHERE id = ?", Integer.class, articleId));
	}

	@Test
	void gettingArticleReturnsArticleAndLearningProgress() throws Exception {
		var createResponse = postArticle(articleRequest(articleId, "Java Basics", "java-basics", 1));
		var response = get("/api/v1/articles/" + articleId);

		assertEquals(201, createResponse.statusCode());
		assertEquals(200, response.statusCode());
		assertTrue(response.body().contains("\"article\":{\"id\":\"" + articleId + "\""));
		assertTrue(response.body().contains("\"progress\":{\"articleId\":\"" + articleId + "\""));
		assertTrue(response.body().contains("\"status\":\"NOT_STARTED\""));
		assertTrue(response.body().contains("\"exerciseStatus\":\"NOT_STARTED\""));
	}

	@Test
	void gettingUnknownArticleReturnsNotFound() throws Exception {
		var response = get("/api/v1/articles/" + articleId);

		assertEquals(404, response.statusCode());
		assertTrue(response.body().contains("\"status\":404"));
	}

	@Test
	void listingArticlesReturnsPagedResultsWithDefaultParameters() throws Exception {
		var initialCount = jdbcTemplate.queryForObject("""
				SELECT COUNT(*)
				FROM articles a
				JOIN learning_progress p ON p.article_id = a.id
				""", Long.class);
		var secondArticleId = articleId + "-tie";
		var thirdArticleId = articleId + "-next";
		testArticleIds.add(secondArticleId);
		testArticleIds.add(thirdArticleId);
		var firstCreateResponse = postArticle(articleRequest(articleId, "First", "test-series", 1));
		var secondCreateResponse = postArticle(articleRequest(secondArticleId, "Second", "test-series", 1));
		var thirdCreateResponse = postArticle(articleRequest(thirdArticleId, "Third", "test-series", 2));
		var firstOffset = jdbcTemplate.queryForObject("""
				SELECT COUNT(*)
				FROM articles a
				JOIN learning_progress p ON p.article_id = a.id
				WHERE a.series_id < ?
				   OR (a.series_id = ? AND a.sort_order < ?)
				   OR (a.series_id = ? AND a.sort_order = ? AND a.id < ?)
				""", Long.class, "test-series", "test-series", 1, "test-series", 1, articleId);
		var firstPage = get("/api/v1/articles?page=" + firstOffset + "&size=1");
		var secondPage = get("/api/v1/articles?page=" + (firstOffset + 1) + "&size=1");
		var thirdPage = get("/api/v1/articles?page=" + (firstOffset + 2) + "&size=1");

		assertEquals(201, firstCreateResponse.statusCode());
		assertEquals(201, secondCreateResponse.statusCode());
		assertEquals(201, thirdCreateResponse.statusCode());
		assertEquals(200, firstPage.statusCode());
		assertEquals(200, secondPage.statusCode());
		assertEquals(200, thirdPage.statusCode());
		assertTrue(firstPage.body().contains("\"page\":" + firstOffset));
		assertTrue(firstPage.body().contains("\"size\":1"));
		assertTrue(firstPage.body().contains("\"totalElements\":" + (initialCount + 3)));
		assertTrue(firstPage.body().contains("\"totalPages\":" + (initialCount + 3)));
		assertTrue(firstPage.body().contains("\"progress\""));
		assertEquals(articleId, firstArticleId(firstPage.body()));
		assertEquals(secondArticleId, firstArticleId(secondPage.body()));
		assertEquals(thirdArticleId, firstArticleId(thirdPage.body()));

		var defaultPage = get("/api/v1/articles");
		assertEquals(200, defaultPage.statusCode());
		assertTrue(defaultPage.body().contains("\"page\":0"));
		assertTrue(defaultPage.body().contains("\"size\":20"));
	}

	@Test
	void invalidPageParametersReturnBadRequest() throws Exception {
		var negativePage = get("/api/v1/articles?page=-1");
		var oversizedPage = get("/api/v1/articles?size=101");
		var nonNumericPage = get("/api/v1/articles?page=not-a-number");

		assertEquals(400, negativePage.statusCode());
		assertEquals(400, oversizedPage.statusCode());
		assertEquals(400, nonNumericPage.statusCode());
		assertTrue(negativePage.body().contains("\"status\":400"));
		assertTrue(oversizedPage.body().contains("\"status\":400"));
		assertTrue(nonNumericPage.body().contains("\"status\":400"));
	}

	private HttpResponse<String> postArticle(String requestBody) throws Exception {
		var request = HttpRequest.newBuilder()
				.uri(URI.create("http://127.0.0.1:" + port + "/api/v1/articles"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(requestBody))
				.build();
		return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> get(String path) throws Exception {
		var request = HttpRequest.newBuilder()
				.uri(URI.create("http://127.0.0.1:" + port + path))
				.GET()
				.build();
		return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
	}

	private String firstArticleId(String responseBody) {
		var itemsStart = responseBody.indexOf("\"items\":[");
		assertTrue(itemsStart >= 0);
		var idStart = responseBody.indexOf("\"id\":\"", itemsStart) + "\"id\":\"".length();
		var idEnd = responseBody.indexOf('"', idStart);
		assertTrue(idEnd > idStart);
		return responseBody.substring(idStart, idEnd);
	}

	private String articleRequest(String id, String title, String seriesId, int sortOrder) {
		return """
				{
				  "id": "%s",
				  "title": "%s",
				  "seriesId": "%s",
				  "url": null,
				  "sortOrder": %d
				}
				""".formatted(id, title, seriesId, sortOrder);
	}
}
