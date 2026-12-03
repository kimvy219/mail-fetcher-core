package com.sgh.mailfetcher.plugins.dfs;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import com.sgh.mailfetcher.processor.builtin.AttachmentCollectorSettings;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * Settings of the {@code dfs} processor ({@code processor.settings}). Besides the collector output
 * (output-dir, save-eml, signal) it configures the PDF checks and the CSV master-data route. Default reject
 * codes are those of the DPP mail-fetcher ({@code conf/config-project.json}), typos included, because the email
 * templates are registered under these names.
 */
@Getter
@Setter
@ToString(callSuper = true)
public class DfsSettings extends AttachmentCollectorSettings {

	@Valid
	@NotNull
	private PdfValidation pdf = new PdfValidation();

	@Valid
	@NotNull
	private MasterData masterData = new MasterData();

	@Getter
	@Setter
	@ToString
	public static class PdfValidation {

		private boolean enabled = true;

		/** extension of the attachments to validate */
		@NotBlank
		private String extension = "pdf";

		/** comma separated characters a PDF file name must not contain */
		private String specialCharacters = "#,$,@,!,%,^,&";

		@NotBlank
		private String specialCharactersCode = "Mai_contains_pdf_but_pdf_has_special_characters";
		@NotBlank
		private String emptyCode = "Mai_contains_pdf_but_pdf_is_empty";
		@NotBlank
		private String encryptedCode = "Mai_contains_pdf_but_pdf_is_password_protected";
		@NotBlank
		private String invalidCode = "Mai_contains_pdf_but_pdf_is_invalid";

		public Set<String> specialCharacterSet() {
			if (specialCharacters == null) {
				return Set.of();
			}
			return Arrays.stream(specialCharacters.split(","))
					.map(String::trim)
					.filter(character -> !character.isEmpty())
					.collect(Collectors.toUnmodifiableSet());
		}

		public String normalizedExtension() {
			final String trimmed = extension.trim().toLowerCase(Locale.ROOT);
			return trimmed.startsWith(".") ? trimmed.substring(1) : trimmed;
		}
	}

	/**
	 * CSV master data sent to the same mailbox: when a mail contains such an attachment it takes this route
	 * (rules and PDFs are ignored, like in DPP). Files keep their original name and replace an existing file.
	 */
	@Getter
	@Setter
	@ToString
	public static class MasterData {

		private boolean enabled;

		private String outputDir;

		/** comma separated */
		@NotBlank
		private String extensions = "csv";

		@AssertTrue(message = "master-data.output-dir is required when master-data is enabled")
		public boolean isOutputDirSetWhenEnabled() {
			return !enabled || (outputDir != null && !outputDir.isBlank());
		}

		public Set<String> extensionSet() {
			return Arrays.stream(extensions.split(","))
					.map(String::trim)
					.map(ext -> ext.toLowerCase(Locale.ROOT))
					.map(ext -> ext.startsWith(".") ? ext.substring(1) : ext)
					.filter(ext -> !ext.isEmpty())
					.collect(Collectors.toUnmodifiableSet());
		}
	}
}
