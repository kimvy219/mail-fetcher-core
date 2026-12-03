package com.sgh.mailfetcher.processor;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

/** What a processor did with one mail. Create it with the static factories. */
@Getter
@ToString
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class ProcessingResult {

	private final ProcessingOutcome outcome;
	/** reject code for {@link ProcessingOutcome#REJECTED}, selects the bounce template */
	private final String code;
	private final String message;
	@ToString.Exclude
	private final Throwable error;
	/** files written for downstream systems */
	private final List<Path> outputs;

	public static ProcessingResult succeeded(final List<Path> outputs) {
		return new ProcessingResult(ProcessingOutcome.SUCCEEDED, null, null, null, List.copyOf(outputs));
	}

	public static ProcessingResult rejected(final String code, final String message) {
		Objects.requireNonNull(code, "reject code");
		return new ProcessingResult(ProcessingOutcome.REJECTED, code, message, null, List.of());
	}

	public static ProcessingResult failed(final String message, final Throwable error) {
		return new ProcessingResult(ProcessingOutcome.FAILED, null, message, error, List.of());
	}

	public static ProcessingResult skipped(final String reason) {
		return new ProcessingResult(ProcessingOutcome.SKIPPED, null, reason, null, List.of());
	}

	public Optional<Throwable> getErrorIfAny() {
		return Optional.ofNullable(error);
	}

	public boolean is(final ProcessingOutcome expected) {
		return outcome == expected;
	}
}
