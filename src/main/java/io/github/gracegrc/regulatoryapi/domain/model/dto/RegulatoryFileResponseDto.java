package io.github.gracegrc.regulatoryapi.domain.model.dto;

import io.github.gracegrc.regulatoryapi.domain.model.entity.IngestionStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record RegulatoryFileResponseDto(
		UUID id,
		UUID frameworkId,
		String title,
		String sourceUrl,
		String versionLabel,
		LocalDate publicationDate,
		IngestionStatus ingestionStatus,
		String objectKey,
		String contentType,
		Long sizeBytes,
		String sha256,
		String originalFileName,
		String acquisitionMethod,
		Instant storedAt,
		String storedBy,
		Instant ingestedAt,
		Instant createdAt,
		String createdBy) {
}
