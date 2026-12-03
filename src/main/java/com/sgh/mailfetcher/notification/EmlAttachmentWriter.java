package com.sgh.mailfetcher.notification;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.config.NotificationSettings;
import com.sgh.mailfetcher.engine.MailJob;
import com.sgh.mailfetcher.mail.InboundMail;
import com.sgh.mailfetcher.support.SafePaths;

import lombok.extern.slf4j.Slf4j;

/**
 * Saves the original mail so it can be attached to a bounce. The email sender reads the file, so it must be on
 * a shared location; {@code mountPoint} rewrites the path to how the email sender sees it.
 */
@Slf4j
@Component
public class EmlAttachmentWriter {

	public Optional<String> write(final MailJob job, final InboundMail mail, final String emailName) {
		final NotificationSettings settings = job.getNotification();
		final Path directory = settings.getAttachmentDir() == null || settings.getAttachmentDir().isBlank()
				? job.getWorkspace().resolve("notification")
				: Path.of(settings.getAttachmentDir());
		final String fileName = emailName + ".eml";
		try {
			final Path file = SafePaths.resolveInside(directory, fileName);
			mail.writeEml(file);
			return Optional.of(sharedPath(settings, file));
		} catch (IOException | RuntimeException e) {
			log.warn("[{}] cannot save mail {} for the bounce, sending it without attachment: {}", job.getName(),
					emailName, e.getMessage());
			return Optional.empty();
		}
	}

	private static String sharedPath(final NotificationSettings settings, final Path file) {
		final String mountPoint = settings.getMountPoint();
		if (mountPoint == null || mountPoint.isBlank()) {
			return file.toAbsolutePath().toString();
		}
		final String prefix = mountPoint.endsWith("/") ? mountPoint : mountPoint + "/";
		return prefix + file.getFileName();
	}
}
