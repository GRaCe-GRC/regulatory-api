package io.github.gracegrc.regulatoryapi.domain.model.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.InsertOnlyProperty;
import org.springframework.data.relational.core.mapping.Table;

@Table("files")
public record FileEntity(
		@Id UUID id,
		UUID frameworkId,
		String title,
		String sourceUrl,
		String versionLabel,
		LocalDate publicationDate,
		@InsertOnlyProperty IngestionStatus ingestionStatus,
		@InsertOnlyProperty String objectKey,
		@InsertOnlyProperty String contentType,
		@InsertOnlyProperty Long sizeBytes,
		@InsertOnlyProperty String sha256,
		@InsertOnlyProperty String originalFileName,
		@InsertOnlyProperty String acquisitionMethod,
		@InsertOnlyProperty Instant storedAt,
		@InsertOnlyProperty String storedBy,
		@InsertOnlyProperty Instant ingestedAt,
		@InsertOnlyProperty Instant createdAt,
		@InsertOnlyProperty String createdBy) {
}
