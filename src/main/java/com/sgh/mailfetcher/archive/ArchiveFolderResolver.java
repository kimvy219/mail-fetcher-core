package com.sgh.mailfetcher.archive;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.config.ArchiveSettings;
import com.sgh.mailfetcher.processor.ProcessingOutcome;

/** Outcome to archive folder name; skipped mails are not archived. */
@Component
public class ArchiveFolderResolver {

	public Optional<String> statusFolder(final ArchiveSettings settings, final ProcessingOutcome outcome) {
		return switch (outcome) {
			case SUCCEEDED -> Optional.of(settings.getSucceedFolder());
			case REJECTED -> Optional.of(settings.getBusinessFolder());
			case FAILED -> Optional.of(settings.getTechnicalFolder());
			case SKIPPED -> Optional.empty();
		};
	}
}
