package io.github.gracegrc.regulatoryapi.domain.model.exception;

public class ObjectKeyAlreadyExistsException extends RuntimeException {

	public ObjectKeyAlreadyExistsException(String objectKey) {
		super("Another file already uses the object key '" + objectKey + "'");
	}

}
