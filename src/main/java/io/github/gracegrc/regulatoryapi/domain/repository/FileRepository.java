package io.github.gracegrc.regulatoryapi.domain.repository;

import io.github.gracegrc.regulatoryapi.domain.model.entity.FileEntity;
import io.github.gracegrc.regulatoryapi.domain.model.entity.IngestionStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jdbc.repository.query.Modifying;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;

public interface FileRepository extends ListCrudRepository<FileEntity, UUID> {

	List<FileEntity> findByFrameworkId(UUID frameworkId);

	@Modifying
	@Query("""
			UPDATE files SET ingestion_status = :status, object_key = :objectKey, content_type = :contentType,
			    size_bytes = :sizeBytes, sha256 = :sha256, original_file_name = :originalFileName,
			    acquisition_method = :acquisitionMethod, stored_at = :storedAt, stored_by = :storedBy
			WHERE id = :id AND ingestion_status = :currentStatus
			""")
	int storeContent(UUID id, IngestionStatus currentStatus, IngestionStatus status, String objectKey,
			String contentType, Long sizeBytes, String sha256, String originalFileName, String acquisitionMethod,
			Instant storedAt, String storedBy);

	@Modifying
	@Query("""
			UPDATE files SET ingestion_status = :status, ingested_at = :ingestedAt
			WHERE id = :id AND ingestion_status = :currentStatus
			""")
	int markIngested(UUID id, IngestionStatus currentStatus, IngestionStatus status, Instant ingestedAt);

}
