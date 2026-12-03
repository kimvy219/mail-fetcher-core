package com.sgh.mailfetcher.processor.builtin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.mail.InboundMail;
import com.sgh.mailfetcher.mail.MailAttachment;
import com.sgh.mailfetcher.processor.MailContext;
import com.sgh.mailfetcher.processor.ProcessingResult;
import com.sgh.mailfetcher.processor.attachment.AttachmentHandler;
import com.sgh.mailfetcher.processor.attachment.AttachmentRejectedException;
import com.sgh.mailfetcher.processor.attachment.AttachmentTarget;
import com.sgh.mailfetcher.support.FileNameGenerator;
import com.sgh.mailfetcher.support.SafePaths;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Shared output step of processors: hands every attachment with a configured handler to that handler (into
 * {@code <outputDir>/data/<emailName>/}), optionally keeps the original mail and writes the signal file last.
 * Output layout matches the DPP mail-fetcher.
 * <p>
 * All or nothing: when a step fails or a handler rejects an attachment, the files written for this mail are
 * removed again.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AttachmentCollector {

	private final FileNameGenerator fileNames;

	public ProcessingResult collect(final MailContext context, final AttachmentCollectorSettings settings)
			throws IOException {
		final InboundMail mail = context.getMail();
		final Path outputRoot = Path.of(settings.getOutputDir());
		final Path dataDir = outputRoot.resolve("data").resolve(context.getEmailName());
		final List<Path> written = new ArrayList<>();
		try {
			int index = 0;
			for (final MailAttachment attachment : mail.getAttachments()) {
				final Optional<AttachmentHandler> handler = context.getHandlers().forExtension(attachment.getExtension());
				if (handler.isEmpty()) {
					log.debug("[{}] no handler for {}, ignored", context.getJobName(), attachment.getFileName());
					continue;
				}
				index++;
				final String fileName = fileNames.attachmentFileName(context.getProcessedAt(), attachment.getFileName(), index);
				written.add(handler.get().handle(attachment, AttachmentTarget.of(dataDir, fileName)));
			}
			if (written.isEmpty()) {
				return ProcessingResult.rejected(settings.getNothingCollectedCode(),
						"no attachment with a configured handler " + context.getHandlers().extensions());
			}
			if (settings.isSaveEml()) {
				written.add(saveEml(context, settings));
			}
			if (settings.getSignal().isEnabled()) {
				// last step: downstream systems may start as soon as the signal exists
				written.add(writeSignal(context, settings, outputRoot));
			}
			log.info("[{}] mail {} collected into {} file(s) as {}", context.getJobName(), mail.describe(),
					written.size(), context.getEmailName());
			return ProcessingResult.succeeded(written);
		} catch (AttachmentRejectedException e) {
			deleteQuietly(written, dataDir);
			return ProcessingResult.rejected(e.getCode(), e.getMessage());
		} catch (IOException | RuntimeException e) {
			deleteQuietly(written, dataDir);
			throw e;
		}
	}

	/** {@code <emlDir>/<yyyyMMdd>/<emailName>/<emailName>.eml}; emlDir defaults to {@code <outputDir>/park} */
	public Path saveEml(final MailContext context, final AttachmentCollectorSettings settings) throws IOException {
		final Path emlRoot = settings.getEmlDir() == null || settings.getEmlDir().isBlank()
				? Path.of(settings.getOutputDir()).resolve("park")
				: Path.of(settings.getEmlDir());
		final Path target = emlRoot.resolve(fileNames.day(context.getProcessedAt()))
				.resolve(context.getEmailName())
				.resolve(context.getEmailName() + ".eml");
		context.getMail().writeEml(target);
		return target;
	}

	private Path writeSignal(final MailContext context, final AttachmentCollectorSettings settings,
			final Path outputRoot) throws IOException {
		final AttachmentCollectorSettings.Signal signal = settings.getSignal();
		final Path signalDir = signal.getDir() == null || signal.getDir().isBlank()
				? outputRoot.resolve("signal")
				: Path.of(signal.getDir());
		Files.createDirectories(signalDir);
		final Path file = SafePaths.resolveInside(signalDir, context.getEmailName() + "." + signal.getExtension());
		final String sender = context.getMail().getFrom().orElse("");
		Files.writeString(file, sender, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
		return file;
	}

	private static void deleteQuietly(final List<Path> files, final Path dataDir) {
		for (final Path file : files) {
			try {
				Files.deleteIfExists(file);
			} catch (IOException e) {
				log.warn("cannot remove partial output {}: {}", file, e.getMessage());
			}
		}
		if (Files.isDirectory(dataDir)) {
			try (Stream<Path> paths = Files.walk(dataDir)) {
				paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
			} catch (IOException e) {
				log.warn("cannot remove partial output {}: {}", dataDir, e.getMessage());
			}
		}
	}
}
