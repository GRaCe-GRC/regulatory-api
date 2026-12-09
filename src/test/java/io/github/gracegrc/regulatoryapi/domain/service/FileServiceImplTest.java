package io.github.gracegrc.regulatoryapi.domain.service;

import static io.github.gracegrc.regulatoryapi.domain.model.entity.IngestionStatus.AWAITING_CONTENT;
import static io.github.gracegrc.regulatoryapi.domain.model.entity.IngestionStatus.INGESTED;
import static io.github.gracegrc.regulatoryapi.domain.model.entity.IngestionStatus.STORED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;

import io.github.gracegrc.regulatoryapi.domain.model.dto.RegulatoryFileContentRequestDto;
import io.github.gracegrc.regulatoryapi.domain.model.dto.RegulatoryFileRequestDto;
import io.github.gracegrc.regulatoryapi.domain.model.dto.RegulatoryFileResponseDto;
import io.github.gracegrc.regulatoryapi.domain.model.dto.RegulatoryFileUpdateRequestDto;
import io.github.gracegrc.regulatoryapi.domain.model.entity.FileEntity;
import io.github.gracegrc.regulatoryapi.domain.model.entity.IngestionStatus;
import io.github.gracegrc.regulatoryapi.domain.model.exception.FileHasOtherContentException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.FileHasRequirementsException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.FileNotFoundException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.FrameworkNotFoundException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.IngestionStatusChangeNotAllowedException;
import io.github.gracegrc.regulatoryapi.domain.model.exception.ObjectKeyAlreadyExistsException;
import io.github.gracegrc.regulatoryapi.domain.repository.FileRepository;
import io.github.gracegrc.regulatoryapi.domain.repository.FrameworkRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;

@ExtendWith(MockitoExtension.class)
class FileServiceImplTest {

	private static final UUID ID = UUID.fromString("c4d5e6f7-1a2b-4c3d-8e9f-0a1b2c3d4e50");

	private static final UUID FRAMEWORK_ID = UUID.fromString("8b1e4c2a-5f3d-4a7e-b9c6-1d2e3f4a5b60");

	private static final Instant CREATED_AT = Instant.parse("2026-10-01T10:15:30Z");

	private static final Instant STORED_AT = Instant.parse("2026-10-02T08:00:00Z");

	private static final Instant INGESTED_AT = Instant.parse("2026-10-02T08:00:05Z");

	private static final LocalDate PUBLISHED = LocalDate.parse("2024-07-09");

	private static final String SHA256 = "a".repeat(64);

	private static final String OTHER_SHA256 = "b".repeat(64);

	private static final String OBJECT_KEY = "files/" + ID + "/" + SHA256 + ".pdf";

	private static final RegulatoryFileRequestDto REQUEST = new RegulatoryFileRequestDto(FRAMEWORK_ID,
			"CRR consolidated text", "https://example.org/crr.pdf", "2024-07", PUBLISHED, "admin-console");

	private static final RegulatoryFileContentRequestDto CONTENT = new RegulatoryFileContentRequestDto(OBJECT_KEY,
			"application/pdf", 1834521L, SHA256, "crr.pdf", "UPLOAD", "admin-console");

	private static final FileEntity EXISTING = awaiting();

	@Mock
	private FileRepository fileRepository;

	@Mock
	private FrameworkRepository frameworkRepository;

	@InjectMocks
	private FileServiceImpl fileService;

	@Captor
	private ArgumentCaptor<FileEntity> saved;

	@Captor
	private ArgumentCaptor<Instant> time;

	private static FileEntity awaiting() {
		return new FileEntity(ID, FRAMEWORK_ID, "CRR consolidated text", "https://example.org/crr.pdf", "2024-07",
				PUBLISHED, AWAITING_CONTENT, null, null, null, null, null, null, null, null, null, CREATED_AT,
				"admin-console");
	}

	private static FileEntity withStatus(IngestionStatus status) {
		return new FileEntity(ID, FRAMEWORK_ID, "CRR consolidated text", "https://example.org/crr.pdf", "2024-07",
				PUBLISHED, status, OBJECT_KEY, "application/pdf", 1834521L, SHA256, "crr.pdf", "UPLOAD", STORED_AT,
				"admin-console", status == INGESTED ? INGESTED_AT : null, CREATED_AT, "admin-console");
	}

	private static FileEntity inStatus(IngestionStatus status) {
		return status == AWAITING_CONTENT ? awaiting() : withStatus(status);
	}

	@Test
	void createSavesTheFileAwaitingContentWithTheCurrentTime() {
		given(frameworkRepository.existsById(FRAMEWORK_ID)).willReturn(true);
		given(fileRepository.save(any())).willAnswer(invocation -> {
			FileEntity entity = invocation.getArgument(0);
			return new FileEntity(ID, entity.frameworkId(), entity.title(), entity.sourceUrl(), entity.versionLabel(),
					entity.publicationDate(), entity.ingestionStatus(), null, null, null, null, null, null, null, null,
					null, entity.createdAt(), entity.createdBy());
		});
		Instant before = Instant.now();

		UUID id = fileService.create(REQUEST);

		then(fileRepository).should().save(saved.capture());
		assertThat(saved.getValue().id()).isNull();
		assertThat(saved.getValue().frameworkId()).isEqualTo(FRAMEWORK_ID);
		assertThat(saved.getValue().publicationDate()).isEqualTo(PUBLISHED);
		assertThat(saved.getValue().ingestionStatus()).isEqualTo(AWAITING_CONTENT);
		assertThat(saved.getValue().objectKey()).isNull();
		assertThat(saved.getValue().sha256()).isNull();
		assertThat(saved.getValue().storedAt()).isNull();
		assertThat(saved.getValue().ingestedAt()).isNull();
		assertThat(saved.getValue().createdAt()).isBetween(before, Instant.now());
		assertThat(saved.getValue().createdBy()).isEqualTo("admin-console");
		assertThat(id).isEqualTo(ID);
	}

	@Test
	void createWithAnUnknownFrameworkThrowsNotFoundAndSavesNothing() {
		given(frameworkRepository.existsById(FRAMEWORK_ID)).willReturn(false);

		assertThatThrownBy(() -> fileService.create(REQUEST)).isInstanceOf(FrameworkNotFoundException.class)
			.hasMessage("Framework " + FRAMEWORK_ID + " not found");
		then(fileRepository).should(never()).save(any());
	}

	@Test
	void findAllWithoutAFrameworkReturnsEveryFile() {
		given(fileRepository.findAll()).willReturn(List.of(EXISTING));

		assertThat(fileService.findAll(null)).extracting(RegulatoryFileResponseDto::id).containsExactly(ID);
		then(fileRepository).should(never()).findByFrameworkId(any());
	}

	@Test
	void findAllWithAFrameworkReturnsItsFiles() {
		given(fileRepository.findByFrameworkId(FRAMEWORK_ID)).willReturn(List.of(EXISTING));

		assertThat(fileService.findAll(FRAMEWORK_ID)).extracting(RegulatoryFileResponseDto::id).containsExactly(ID);
		then(fileRepository).should(never()).findAll();
	}

	@Test
	void findByIdReturnsTheFileWithItsStorageFields() {
		given(fileRepository.findById(ID)).willReturn(Optional.of(withStatus(INGESTED)));

		assertThat(fileService.findById(ID)).isEqualTo(new RegulatoryFileResponseDto(ID, FRAMEWORK_ID,
				"CRR consolidated text", "https://example.org/crr.pdf", "2024-07", PUBLISHED, INGESTED, OBJECT_KEY,
				"application/pdf", 1834521L, SHA256, "crr.pdf", "UPLOAD", STORED_AT, "admin-console", INGESTED_AT,
				CREATED_AT, "admin-console"));
	}

	@Test
	void findByIdWithAnUnknownIdThrowsNotFound() {
		given(fileRepository.findById(ID)).willReturn(Optional.empty());

		assertThatThrownBy(() -> fileService.findById(ID)).isInstanceOf(FileNotFoundException.class)
			.hasMessage("File " + ID + " not found");
	}

	@Test
	void updateChangesTitleSourceVersionAndPublicationDateOnly() {
		given(fileRepository.findById(ID)).willReturn(Optional.of(EXISTING));
		given(fileRepository.save(any())).willAnswer(invocation -> invocation.getArgument(0));

		RegulatoryFileResponseDto response = fileService.update(ID,
				new RegulatoryFileUpdateRequestDto("CRR", null, "2025-01", LocalDate.parse("2025-01-01")));

		assertThat(response).isEqualTo(new RegulatoryFileResponseDto(ID, FRAMEWORK_ID, "CRR", null, "2025-01",
				LocalDate.parse("2025-01-01"), AWAITING_CONTENT, null, null, null, null, null, null, null, null, null,
				CREATED_AT, "admin-console"));
	}

	@Test
	void updateKeepsTheStorageFieldsAndTheStatus() {
		given(fileRepository.findById(ID)).willReturn(Optional.of(withStatus(INGESTED)));
		given(fileRepository.save(any())).willAnswer(invocation -> invocation.getArgument(0));

		fileService.update(ID, new RegulatoryFileUpdateRequestDto("CRR", null, null, null));

		then(fileRepository).should().save(saved.capture());
		assertThat(saved.getValue()).isEqualTo(new FileEntity(ID, FRAMEWORK_ID, "CRR", null, null, null, INGESTED,
				OBJECT_KEY, "application/pdf", 1834521L, SHA256, "crr.pdf", "UPLOAD", STORED_AT, "admin-console",
				INGESTED_AT, CREATED_AT, "admin-console"));
	}

	@Test
	void updateWithAnUnknownIdThrowsNotFoundAndSavesNothing() {
		given(fileRepository.findById(ID)).willReturn(Optional.empty());

		assertThatThrownBy(() -> fileService.update(ID, new RegulatoryFileUpdateRequestDto("CRR", null, null, null)))
			.isInstanceOf(FileNotFoundException.class);
		then(fileRepository).should(never()).save(any());
	}

	@Test
	void storeContentOnAFileAwaitingContentStoresItWithTheCurrentTime() {
		given(fileRepository.storeContent(eq(ID), eq(AWAITING_CONTENT), eq(STORED), eq(OBJECT_KEY),
				eq("application/pdf"), eq(1834521L), eq(SHA256), eq("crr.pdf"), eq("UPLOAD"), any(),
				eq("admin-console")))
			.willReturn(1);
		given(fileRepository.findById(ID)).willReturn(Optional.of(withStatus(STORED)));
		Instant before = Instant.now();

		RegulatoryFileResponseDto response = fileService.storeContent(ID, CONTENT);

		then(fileRepository).should()
			.storeContent(eq(ID), eq(AWAITING_CONTENT), eq(STORED), anyString(), anyString(), anyLong(),
					anyString(), anyString(), anyString(), time.capture(), anyString());
		assertThat(time.getValue()).isBetween(before, Instant.now());
		assertThat(response.ingestionStatus()).isEqualTo(STORED);
		assertThat(response.sha256()).isEqualTo(SHA256);
	}

	@Test
	void storeContentWithTheSameChecksumChangesNothingAndReturnsTheFile() {
		given(fileRepository.storeContent(eq(ID), eq(AWAITING_CONTENT), eq(STORED), anyString(), anyString(),
				anyLong(), anyString(), anyString(), anyString(), any(), anyString()))
			.willReturn(0);
		given(fileRepository.findById(ID)).willReturn(Optional.of(withStatus(INGESTED)));

		RegulatoryFileResponseDto response = fileService.storeContent(ID, CONTENT);

		assertThat(response.ingestionStatus()).isEqualTo(INGESTED);
		assertThat(response.storedAt()).isEqualTo(STORED_AT);
		then(fileRepository).should(never()).save(any());
	}

	@Test
	void storeContentWithAnotherChecksumThrowsHasOtherContent() {
		RegulatoryFileContentRequestDto other = new RegulatoryFileContentRequestDto(
				"files/" + ID + "/" + OTHER_SHA256 + ".pdf", "application/pdf", 10L, OTHER_SHA256, "other.pdf",
				"UPLOAD", "admin-console");
		given(fileRepository.storeContent(eq(ID), eq(AWAITING_CONTENT), eq(STORED), anyString(), anyString(),
				anyLong(), anyString(), anyString(), anyString(), any(), anyString()))
			.willReturn(0);
		given(fileRepository.findById(ID)).willReturn(Optional.of(withStatus(STORED)));

		assertThatThrownBy(() -> fileService.storeContent(ID, other)).isInstanceOf(FileHasOtherContentException.class)
			.hasMessage("File " + ID + " already has content. Create a new file for a new version.");
	}

	@Test
	void storeContentOnAnUnknownFileThrowsNotFound() {
		given(fileRepository.storeContent(eq(ID), eq(AWAITING_CONTENT), eq(STORED), anyString(), anyString(),
				anyLong(), anyString(), anyString(), anyString(), any(), anyString()))
			.willReturn(0);
		given(fileRepository.findById(ID)).willReturn(Optional.empty());

		assertThatThrownBy(() -> fileService.storeContent(ID, CONTENT)).isInstanceOf(FileNotFoundException.class);
	}

	@Test
	void storeContentWithAnObjectKeyOfAnotherFileThrowsAlreadyExists() {
		given(fileRepository.storeContent(eq(ID), eq(AWAITING_CONTENT), eq(STORED), anyString(), anyString(),
				anyLong(), anyString(), anyString(), anyString(), any(), anyString()))
			.willThrow(new DuplicateKeyException("files_object_key_key"));

		assertThatThrownBy(() -> fileService.storeContent(ID, CONTENT))
			.isInstanceOf(ObjectKeyAlreadyExistsException.class)
			.hasMessage("Another file already uses the object key '" + OBJECT_KEY + "'");
		then(fileRepository).should(never()).findById(any());
	}

	@Test
	void updateIngestionStatusFromStoredToIngestedMarksTheFileIngested() {
		given(fileRepository.findById(ID)).willReturn(Optional.of(withStatus(STORED)),
				Optional.of(withStatus(INGESTED)));
		given(fileRepository.markIngested(eq(ID), eq(STORED), eq(INGESTED), any())).willReturn(1);
		Instant before = Instant.now();

		RegulatoryFileResponseDto response = fileService.updateIngestionStatus(ID,
				INGESTED);

		then(fileRepository).should().markIngested(eq(ID), eq(STORED), eq(INGESTED), time.capture());
		assertThat(time.getValue()).isBetween(before, Instant.now());
		assertThat(response.ingestionStatus()).isEqualTo(INGESTED);
		assertThat(response.ingestedAt()).isEqualTo(INGESTED_AT);
	}

	@ParameterizedTest
	@EnumSource(IngestionStatus.class)
	void updateIngestionStatusToTheCurrentStatusChangesNothing(IngestionStatus status) {
		given(fileRepository.findById(ID)).willReturn(Optional.of(inStatus(status)));

		RegulatoryFileResponseDto response = fileService.updateIngestionStatus(ID,
				status);

		assertThat(response.ingestionStatus()).isEqualTo(status);
		then(fileRepository).should(never()).markIngested(any(), any(), any(), any());
	}

	@ParameterizedTest
	@CsvSource({ "AWAITING_CONTENT, STORED", "AWAITING_CONTENT, INGESTED", "STORED, AWAITING_CONTENT",
			"INGESTED, AWAITING_CONTENT", "INGESTED, STORED" })
	void updateIngestionStatusWithAForbiddenChangeThrowsNotAllowed(IngestionStatus from, IngestionStatus to) {
		given(fileRepository.findById(ID)).willReturn(Optional.of(inStatus(from)));

		assertThatThrownBy(
				() -> fileService.updateIngestionStatus(ID, to))
			.isInstanceOf(IngestionStatusChangeNotAllowedException.class)
			.hasMessage("File " + ID + " cannot change its ingestion status from " + from + " to " + to + ".");
		then(fileRepository).should(never()).markIngested(any(), any(), any(), any());
	}

	@Test
	void updateIngestionStatusThatAConcurrentRequestAlreadyMadeReturnsTheFile() {
		given(fileRepository.findById(ID)).willReturn(Optional.of(withStatus(STORED)),
				Optional.of(withStatus(INGESTED)));
		given(fileRepository.markIngested(eq(ID), eq(STORED), eq(INGESTED), any())).willReturn(0);

		RegulatoryFileResponseDto response = fileService.updateIngestionStatus(ID,
				INGESTED);

		assertThat(response.ingestionStatus()).isEqualTo(INGESTED);
	}

	@Test
	void updateIngestionStatusThatLosesToAnotherChangeThrowsNotAllowed() {
		given(fileRepository.findById(ID)).willReturn(Optional.of(withStatus(STORED)), Optional.of(awaiting()));
		given(fileRepository.markIngested(eq(ID), eq(STORED), eq(INGESTED), any())).willReturn(0);

		assertThatThrownBy(() -> fileService.updateIngestionStatus(ID,
				INGESTED))
			.isInstanceOf(IngestionStatusChangeNotAllowedException.class);
	}

	@Test
	void updateIngestionStatusOfAnUnknownFileThrowsNotFound() {
		given(fileRepository.findById(ID)).willReturn(Optional.empty());

		assertThatThrownBy(() -> fileService.updateIngestionStatus(ID,
				INGESTED))
			.isInstanceOf(FileNotFoundException.class);
		then(fileRepository).should(never()).markIngested(any(), any(), any(), any());
	}

	@Test
	void deleteRemovesAnExistingFile() {
		given(fileRepository.existsById(ID)).willReturn(true);

		fileService.delete(ID);

		then(fileRepository).should().deleteById(ID);
	}

	@Test
	void deleteWithAnUnknownIdThrowsNotFoundAndDeletesNothing() {
		given(fileRepository.existsById(ID)).willReturn(false);

		assertThatThrownBy(() -> fileService.delete(ID)).isInstanceOf(FileNotFoundException.class);
		then(fileRepository).should(never()).deleteById(any());
	}

	@Test
	void deleteOfAFileWithRequirementsThrowsHasRequirements() {
		given(fileRepository.existsById(ID)).willReturn(true);
		willThrow(new DataIntegrityViolationException("requirements_file_id_fkey")).given(fileRepository)
			.deleteById(ID);

		assertThatThrownBy(() -> fileService.delete(ID)).isInstanceOf(FileHasRequirementsException.class)
			.hasMessage("File " + ID + " has requirements. Delete them first.");
	}

}
