package dev.learningtracker.article;

import dev.learningtracker.progress.LearningProgress;

public record ArticleCatalogEntry(Article article, LearningProgress progress) {
}
