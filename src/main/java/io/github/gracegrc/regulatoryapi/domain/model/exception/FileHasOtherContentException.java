package io.github.gracegrc.regulatoryapi.domain.model.exception;

import java.util.UUID;

public class FileHasOtherContentException extends RuntimeException {

	public FileHasOtherContentException(UUID id) {
		super("File " + id + " already has content. Create a new file for a new version.");
	}

}
