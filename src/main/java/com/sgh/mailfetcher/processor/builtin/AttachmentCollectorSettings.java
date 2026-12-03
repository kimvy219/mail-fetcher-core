package com.sgh.mailfetcher.processor.builtin;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/** Settings of the {@code attachment-collector} processor ({@code processor.settings}). */
@Getter
@Setter
@ToString
public class AttachmentCollectorSettings {

	/** root of the output; attachments go to {@code <outputDir>/data/<emailName>/} */
	@NotBlank
	private String outputDir;

	/** keep a copy of the original mail in {@code <emlDir>/<yyyyMMdd>/<emailName>/<emailName>.eml} */
	private boolean saveEml;

	/** defaults to {@code <outputDir>/park} */
	private String emlDir;

	/** reject code when the mail has no attachment with a configured handler */
	@NotBlank
	private String nothingCollectedCode = "Mail_contains_no_valid_attachment";

	@Valid
	@NotNull
	private Signal signal = new Signal();

	/**
	 * "done" marker for downstream systems, written after all files: {@code <dir>/<emailName>.<extension>}
	 * containing the sender address.
	 */
	@Getter
	@Setter
	@ToString
	public static class Signal {
		private boolean enabled;
		/** defaults to {@code <outputDir>/signal} */
		private String dir;
		@NotBlank
		private String extension = "fetched";
	}
}
