package com.sgh.mailfetcher.engine;

import java.util.List;

import lombok.Getter;

/** Thrown at startup when one or more jobs are misconfigured; the application does not start. */
@Getter
public class InvalidJobConfigurationException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final List<String> errors;

	public InvalidJobConfigurationException(final List<String> errors) {
		super("invalid mail job configuration:\n - " + String.join("\n - ", errors));
		this.errors = List.copyOf(errors);
	}
}
