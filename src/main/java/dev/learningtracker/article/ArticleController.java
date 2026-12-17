package dev.learningtracker.article;

import java.net.URI;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import dev.learningtracker.progress.LearningStatus;

@RestController
@RequestMapping("/api/v1/articles")
public class ArticleController {

	private static final int MAX_PAGE_SIZE = 100;

	private final ArticleService articleService;

	public ArticleController(ArticleService articleService) {
		this.articleService = articleService;
	}

	@PostMapping
	public ResponseEntity<ArticleResponse> register(@Valid @RequestBody ArticleCreateRequest request) {
		Article article = articleService.register(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
				.path("/{articleId}")
				.buildAndExpand(article.id())
				.toUri();
		return ResponseEntity.created(location).body(ArticleResponse.from(article));
	}

	@GetMapping("/{articleId}")
	public ArticleDetailResponse findById(@PathVariable String articleId) {
		return articleService.findDetailById(articleId);
	}

	@GetMapping
	public ArticlePageResponse findPage(
			@RequestParam(required = false) String q,
			@RequestParam(required = false) String seriesId,
			@RequestParam(required = false) LearningStatus status,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		if (page < 0) {
			throw new InvalidPaginationException("page must be zero or greater.");
		}
		if (size < 1 || size > MAX_PAGE_SIZE) {
			throw new InvalidPaginationException("size must be between 1 and 100.");
		}
		ArticleSearchCriteria criteria = ArticleSearchCriteria.of(q, seriesId, status);
		return articleService.findPage(criteria, page, size);
	}
}
