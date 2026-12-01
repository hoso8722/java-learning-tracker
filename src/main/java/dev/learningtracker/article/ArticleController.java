package dev.learningtracker.article;

import java.net.URI;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/articles")
public class ArticleController {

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
}
