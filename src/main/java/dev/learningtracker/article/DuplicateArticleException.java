package dev.learningtracker.article;

public class DuplicateArticleException extends RuntimeException {

	public DuplicateArticleException(String articleId, Throwable cause) {
		super("Article ID '%s' is already registered.".formatted(articleId), cause);
	}
}
