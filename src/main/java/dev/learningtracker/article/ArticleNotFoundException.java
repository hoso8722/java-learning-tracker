package dev.learningtracker.article;

public class ArticleNotFoundException extends RuntimeException {

	public ArticleNotFoundException(String articleId) {
		super("Article ID '%s' was not found.".formatted(articleId));
	}
}
