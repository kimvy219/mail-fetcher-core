package com.sgh.mailfetcher.plugins.dfs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.mail.MailAttachment;
import com.sgh.mailfetcher.processor.attachment.AttachmentRejectedException;

import lombok.extern.slf4j.Slf4j;

/**
 * PDF checks of the DPP mail-fetcher, in the same order: special characters in the file name, empty file,
 * password protected (cannot be opened without a password), unreadable. The first failing check rejects.
 */
@Slf4j
@Component
public class DfsPdfValidator {

	/**
	 * @param fileName name the file will get (SGH name, sanitized and lower case), checked for special characters
	 * @param workDir  directory for the temporary copy
	 * @throws AttachmentRejectedException with the reject code of the failing check
	 */
	public void validate(final MailAttachment attachment, final String fileName,
			final DfsSettings.PdfValidation settings, final Path workDir) throws IOException {
		final Set<String> special = settings.specialCharacterSet();
		for (final String character : special) {
			if (fileName.contains(character)) {
				throw new AttachmentRejectedException(settings.getSpecialCharactersCode(),
						String.format("PDF name '%s' contains special character '%s'", attachment.getFileName(), character));
			}
		}

		Files.createDirectories(workDir);
		final Path copy = Files.createTempFile(workDir, "pdf-check-", ".pdf");
		try {
			Files.delete(copy);
			attachment.saveTo(copy);
			if (Files.size(copy) == 0) {
				throw new AttachmentRejectedException(settings.getEmptyCode(),
						"PDF '" + attachment.getFileName() + "' is empty");
			}
			try (PDDocument document = Loader.loadPDF(copy.toFile())) {
				log.debug("PDF {} is valid, {} page(s)", attachment.getFileName(), document.getNumberOfPages());
			} catch (InvalidPasswordException e) {
				throw new AttachmentRejectedException(settings.getEncryptedCode(),
						"PDF '" + attachment.getFileName() + "' is password protected");
			} catch (IOException e) {
				throw new AttachmentRejectedException(settings.getInvalidCode(),
						"PDF '" + attachment.getFileName() + "' is invalid: " + e.getMessage());
			}
		} finally {
			try {
				Files.deleteIfExists(copy);
			} catch (IOException e) {
				log.warn("cannot delete temporary file {}: {}", copy, e.getMessage());
			}
		}
	}
}
