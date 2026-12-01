package dev.learningtracker.api;

import java.net.URI;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import dev.learningtracker.article.DuplicateArticleException;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(DuplicateArticleException.class)
	public ResponseEntity<ProblemDetail> handleDuplicateArticle(
			DuplicateArticleException exception,
			HttpServletRequest request) {
		ProblemDetail problem = createProblem(
				HttpStatus.CONFLICT,
				"Duplicate article ID",
				exception.getMessage(),
				request);
		return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ProblemDetail> handleInvalidRequest(
			MethodArgumentNotValidException exception,
			HttpServletRequest request) {
		ProblemDetail problem = createProblem(
				HttpStatus.BAD_REQUEST,
				"Invalid request",
				"Request validation failed.",
				request);
		problem.setProperty(
				"errors",
				exception.getBindingResult().getFieldErrors().stream()
						.map(fieldError -> fieldError.getField())
						.distinct()
						.toList());
		return ResponseEntity.badRequest().body(problem);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ProblemDetail> handleUnreadableRequest(
			HttpMessageNotReadableException exception,
			HttpServletRequest request) {
		ProblemDetail problem = createProblem(
				HttpStatus.BAD_REQUEST,
				"Invalid request body",
				"Request body is not valid JSON.",
				request);
		return ResponseEntity.badRequest().body(problem);
	}

	private ProblemDetail createProblem(
			HttpStatus status,
			String title,
			String detail,
			HttpServletRequest request) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		problem.setInstance(URI.create(request.getRequestURI()));
		return problem;
	}
}
