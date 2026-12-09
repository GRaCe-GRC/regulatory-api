package io.github.gracegrc.regulatoryapi.domain.service;

import io.github.gracegrc.regulatoryapi.domain.mapper.RegulatoryFileMapper;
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
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FileServiceImpl implements FileService {

	private final FileRepository fileRepository;

	private final FrameworkRepository frameworkRepository;

	public FileServiceImpl(FileRepository fileRepository, FrameworkRepository frameworkRepository) {
		this.fileRepository = fileRepository;
		this.frameworkRepository = frameworkRepository;
	}

	@Override
	public UUID create(RegulatoryFileRequestDto request) {
		if (!frameworkRepository.existsById(request.frameworkId())) {
			throw new FrameworkNotFoundException(request.frameworkId());
		}
		return fileRepository.save(RegulatoryFileMapper.toEntity(request, IngestionStatus.AWAITING_CONTENT,
				Instant.now())).id();
	}

	@Override
	@Transactional(readOnly = true)
	public List<RegulatoryFileResponseDto> findAll(UUID frameworkId) {
		List<FileEntity> files = frameworkId == null ? fileRepository.findAll()
				: fileRepository.findByFrameworkId(frameworkId);
		return files.stream().map(RegulatoryFileMapper::toResponseDto).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public RegulatoryFileResponseDto findById(UUID id) {
		return RegulatoryFileMapper.toResponseDto(findEntity(id));
	}

	@Override
	public RegulatoryFileResponseDto update(UUID id, RegulatoryFileUpdateRequestDto request) {
		FileEntity file = RegulatoryFileMapper.toEntity(findEntity(id), request);
		return RegulatoryFileMapper.toResponseDto(fileRepository.save(file));
	}

	@Override
	public RegulatoryFileResponseDto storeContent(UUID id, RegulatoryFileContentRequestDto request) {
		int updated;
		try {
			updated = fileRepository.storeContent(id, IngestionStatus.AWAITING_CONTENT, IngestionStatus.STORED,
					request.objectKey(), request.contentType(), request.sizeBytes(), request.sha256(),
					request.originalFileName(), request.acquisitionMethod(), Instant.now(), request.storedBy());
		}
		catch (DuplicateKeyException ex) {
			throw new ObjectKeyAlreadyExistsException(request.objectKey());
		}
		FileEntity file = findEntity(id);
		if (updated == 0 && !request.sha256().equals(file.sha256())) {
			throw new FileHasOtherContentException(id);
		}
		return RegulatoryFileMapper.toResponseDto(file);
	}

	@Override
	public RegulatoryFileResponseDto updateIngestionStatus(UUID id, IngestionStatus status) {
		FileEntity file = findEntity(id);
		if (status == file.ingestionStatus()) {
			return RegulatoryFileMapper.toResponseDto(file);
		}
		if (file.ingestionStatus() != IngestionStatus.STORED || status != IngestionStatus.INGESTED) {
			throw new IngestionStatusChangeNotAllowedException(id, file.ingestionStatus(), status);
		}
		if (fileRepository.markIngested(id, IngestionStatus.STORED, IngestionStatus.INGESTED, Instant.now()) == 1) {
			return RegulatoryFileMapper.toResponseDto(findEntity(id));
		}
		FileEntity current = findEntity(id);
		if (current.ingestionStatus() != IngestionStatus.INGESTED) {
			throw new IngestionStatusChangeNotAllowedException(id, current.ingestionStatus(), status);
		}
		return RegulatoryFileMapper.toResponseDto(current);
	}

	@Override
	public void delete(UUID id) {
		if (!fileRepository.existsById(id)) {
			throw new FileNotFoundException(id);
		}
		try {
			fileRepository.deleteById(id);
		}
		catch (DataIntegrityViolationException ex) {
			throw new FileHasRequirementsException(id);
		}
	}

	private FileEntity findEntity(UUID id) {
		return fileRepository.findById(id).orElseThrow(() -> new FileNotFoundException(id));
	}

}
