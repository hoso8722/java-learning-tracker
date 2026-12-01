package dev.learningtracker.progress;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/articles/{articleId}/progress")
public class LearningProgressController {

	private final LearningProgressService learningProgressService;

	public LearningProgressController(LearningProgressService learningProgressService) {
		this.learningProgressService = learningProgressService;
	}

	@GetMapping
	public LearningProgressResponse findByArticleId(@PathVariable String articleId) {
		return learningProgressService.findByArticleId(articleId);
	}

	@PutMapping
	public LearningProgressResponse update(
			@PathVariable String articleId,
			@Valid @RequestBody LearningProgressUpdateRequest request) {
		return learningProgressService.update(articleId, request);
	}
}
